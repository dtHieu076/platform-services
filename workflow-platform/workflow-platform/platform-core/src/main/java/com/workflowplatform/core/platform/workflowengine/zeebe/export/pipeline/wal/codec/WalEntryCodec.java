package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.codec;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.zip.CRC32;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalCorruptionException;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalEntry;

/**
 * Codec nhị phân cho {@link WalEntry}.
 *
 * <p><b>Định dạng</b> — big-endian:
 *
 * <pre>
 *   offset  size  field
 *   0       4     magic 0x5A454245 ('ZEBE')
 *   4       1     version = 0x01
 *   5       8     sequence (long)
 *   13      8     timestamp epoch-millis (long)
 *   21      8     processInstanceKey (long, -1 nếu null)
 *   29      8     recordKey (long, -1 nếu null)
 *   37      2     valueType length (short, unsigned)
 *   39      N     valueType UTF-8
 *   39+N    2     intent length (short, unsigned)
 *   41+N    M     intent UTF-8
 *   41+N+M  4     payload length (int)
 *   45+N+M  K     payload (opaque bytes)
 *   45+N+M+K 4    CRC32 của payload
 * </pre>
 *
 * <p>Magic + version cho phép forward-compatibility. CRC32 chỉ tính trên payload (không tính
 * metadata) để có thể detect corruption của phần trọng yếu nhất trong khi vẫn cheap.
 */
public final class WalEntryCodec {

    public static final int MAGIC = 0x5A454245; // 'ZEBE'
    public static final byte VERSION = 0x01;
    /** Kích thước phần metadata cố định (magic + version + 5×long + 2×short + int). */
    public static final int METADATA_SIZE = 4 + 1 + 8 + 8 + 8 + 8 + 2 + 2 + 4; // = 45
    /** Kích thước CRC32 ở cuối mỗi entry. */
    public static final int CHECKSUM_SIZE = 4;
    /** Tổng overhead cố định — metadata + CRC (không gồm valueType/intent/payload). */
    public static final int FIXED_OVERHEAD_SIZE = METADATA_SIZE + CHECKSUM_SIZE; // = 49
    public static final int MIN_ENTRY_SIZE = FIXED_OVERHEAD_SIZE;
    private static final long NULL_LONG = -1L;

    private WalEntryCodec() {
    }

    /** Encode một entry thành mảng bytes hoàn chỉnh (self-delimited). */
    public static byte[] encode(WalEntry entry) {
        Objects.requireNonNull(entry, "entry");

        byte[] valueTypeBytes = entry.valueType().getBytes(StandardCharsets.UTF_8);
        byte[] intentBytes = entry.intent() == null ? new byte[0] : entry.intent().getBytes(StandardCharsets.UTF_8);
        byte[] payload = entry.payload();

        if (valueTypeBytes.length > 0xFFFF) {
            throw new IllegalArgumentException("valueType too long: " + valueTypeBytes.length);
        }
        if (intentBytes.length > 0xFFFF) {
            throw new IllegalArgumentException("intent too long: " + intentBytes.length);
        }

        int totalSize = FIXED_OVERHEAD_SIZE + valueTypeBytes.length + intentBytes.length + payload.length;
        ByteBuffer buffer = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN);

        buffer.putInt(MAGIC);
        buffer.put(VERSION);
        buffer.putLong(entry.sequence());
        buffer.putLong(entry.timestamp().toEpochMilli());
        buffer.putLong(entry.processInstanceKey() == null ? NULL_LONG : entry.processInstanceKey());
        buffer.putLong(entry.recordKey() == null ? NULL_LONG : entry.recordKey());
        buffer.putShort((short) valueTypeBytes.length);
        buffer.put(valueTypeBytes);
        buffer.putShort((short) intentBytes.length);
        buffer.put(intentBytes);
        buffer.putInt(payload.length);
        buffer.put(payload);
        buffer.putInt(crc32(payload));

        return buffer.array();
    }

    /** Đọc metadata (fixed header) từ buffer tại offset, KHÔNG copy payload. Dùng cho scan nhanh. */
    public static Header decodeHeader(ByteBuffer buffer, int offset) {
        Objects.requireNonNull(buffer, "buffer");
        ByteBuffer slice = buffer.duplicate().order(ByteOrder.BIG_ENDIAN);
        slice.position(offset);

        int magic = slice.getInt();
        if (magic != MAGIC) {
            throw new WalCorruptionException(
                    "invalid magic at offset " + offset + ": " + Integer.toHexString(magic));
        }
        byte version = slice.get();
        if (version != VERSION) {
            throw new WalCorruptionException("unsupported version: " + version);
        }
        long sequence = slice.getLong();
        long timestampMillis = slice.getLong();
        long processInstanceKey = slice.getLong();
        long recordKey = slice.getLong();
        int valueTypeLen = Short.toUnsignedInt(slice.getShort());
        int intentLen = Short.toUnsignedInt(slice.getShort());
        int payloadLen = slice.getInt();

        int valueTypeStart = slice.position();
        int intentStart = valueTypeStart + valueTypeLen;
        int payloadStart = intentStart + intentLen;
        int checksumStart = payloadStart + payloadLen;
        int totalSize = FIXED_OVERHEAD_SIZE + valueTypeLen + intentLen + payloadLen;

        if (checksumStart + 4 > buffer.limit()) {
            throw new WalCorruptionException("entry extends beyond buffer at offset " + offset);
        }

        return new Header(
                sequence,
                Instant.ofEpochMilli(timestampMillis),
                processInstanceKey == NULL_LONG ? null : processInstanceKey,
                recordKey == NULL_LONG ? null : recordKey,
                valueTypeStart,
                valueTypeLen,
                intentStart,
                intentLen,
                payloadStart,
                payloadLen,
                checksumStart,
                totalSize);
    }

    /** Decode hoàn chỉnh một entry từ buffer tại offset. */
    public static WalEntry decode(ByteBuffer buffer, int offset) {
        Header header = decodeHeader(buffer, offset);
        ByteBuffer slice = buffer.duplicate().order(ByteOrder.BIG_ENDIAN);

        byte[] valueTypeBytes = new byte[header.valueTypeLen()];
        slice.position(header.valueTypeStart());
        slice.get(valueTypeBytes);

        byte[] intentBytes = new byte[header.intentLen()];
        slice.position(header.intentStart());
        slice.get(intentBytes);

        byte[] payload = new byte[header.payloadLen()];
        slice.position(header.payloadStart());
        slice.get(payload);

        slice.position(header.checksumStart());
        int storedCrc = slice.getInt();
        int computedCrc = crc32(payload);
        if (storedCrc != computedCrc) {
            throw new WalCorruptionException(
                    "CRC mismatch at offset " + offset + " seq=" + header.sequence());
        }

        return new WalEntry(
                header.sequence(),
                header.timestamp(),
                new String(valueTypeBytes, StandardCharsets.UTF_8),
                intentBytes.length == 0 ? null : new String(intentBytes, StandardCharsets.UTF_8),
                header.processInstanceKey(),
                header.recordKey(),
                payload);
    }

    /** Trả về tổng số bytes mà một entry sẽ chiếm, không cần encode. */
    public static int encodedSize(WalEntry entry) {
        byte[] valueTypeBytes = entry.valueType().getBytes(StandardCharsets.UTF_8);
        byte[] intentBytes = entry.intent() == null ? new byte[0] : entry.intent().getBytes(StandardCharsets.UTF_8);
        return FIXED_OVERHEAD_SIZE + valueTypeBytes.length + intentBytes.length + entry.payload().length;
    }

    private static int crc32(byte[] bytes) {
        CRC32 crc = new CRC32();
        crc.update(bytes, 0, bytes.length);
        return (int) crc.getValue();
    }

    /** Header của entry — chứa tọa độ các field trong buffer. */
    public record Header(
            long sequence,
            Instant timestamp,
            Long processInstanceKey,
            Long recordKey,
            int valueTypeStart,
            int valueTypeLen,
            int intentStart,
            int intentLen,
            int payloadStart,
            int payloadLen,
            int checksumStart,
            int totalSize) {
    }
}
