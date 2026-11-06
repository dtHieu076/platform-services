package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.segment;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.CRC32;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalCorruptionException;

/**
 * 36-byte fixed header ghi ở đầu mỗi WAL segment. Chứa magic, version, writePosition (end of valid
 * data) — cho recovery biết biên giới an toàn.
 */
public record WalSegmentHeader(long segmentId, long writePosition, long lastDurablePosition) {

    public static final int SIZE = 36;
    public static final int MAGIC = 0x5A454245; // 'ZEBE'
    public static final short VERSION = 1;

    public static WalSegmentHeader empty(long segmentId) {
        return new WalSegmentHeader(segmentId, SIZE, SIZE);
    }

    public byte[] encode() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE).order(ByteOrder.BIG_ENDIAN);
        buf.putInt(MAGIC);
        buf.putShort(VERSION);
        buf.putShort((short) 0); // reserved
        buf.putLong(segmentId);
        buf.putLong(writePosition);
        buf.putLong(lastDurablePosition);
        byte[] out = buf.array();
        CRC32 crc = new CRC32();
        crc.update(out, 0, SIZE - 4);
        ByteBuffer.wrap(out, SIZE - 4, 4).order(ByteOrder.BIG_ENDIAN).putInt((int) crc.getValue());
        return out;
    }

    public static WalSegmentHeader decode(byte[] bytes) {
        if (bytes.length < SIZE) {
            throw new WalCorruptionException("header too short: " + bytes.length);
        }
        ByteBuffer buf = ByteBuffer.wrap(bytes, 0, SIZE).order(ByteOrder.BIG_ENDIAN);
        int magic = buf.getInt();
        if (magic != MAGIC) {
            throw new WalCorruptionException("invalid header magic: " + Integer.toHexString(magic));
        }
        short version = buf.getShort();
        if (version != VERSION) {
            throw new WalCorruptionException("unsupported header version: " + version);
        }
        buf.getShort(); // reserved
        long segmentId = buf.getLong();
        long writePosition = buf.getLong();
        long lastDurablePosition = buf.getLong();
        int storedCrc = buf.getInt();
        CRC32 crc = new CRC32();
        crc.update(bytes, 0, SIZE - 4);
        if ((int) crc.getValue() != storedCrc) {
            throw new WalCorruptionException("header crc mismatch");
        }
        return new WalSegmentHeader(segmentId, writePosition, lastDurablePosition);
    }

    /**
     * Kiểm tra 32 byte đầu của file có phải là legacy format (WAL entry cũ không có header) không.
     *
     * <p>Legacy entry: 4 byte magic (giống) + 1 byte entry-version (0x01) + byte đầu sequence. Khi
     * đọc 2 byte liên tiếp tại offset 4 như short big-endian sẽ ra 0x0100 = 256 — không phải version
     * header hợp lệ (1). Đây là dấu hiệu chắc chắn của legacy.
     */
    public static boolean isLegacyHeader(byte[] firstBytes) {
        if (firstBytes == null || firstBytes.length < 6)
            return false;
        ByteBuffer buf = ByteBuffer.wrap(firstBytes, 0, 6).order(ByteOrder.BIG_ENDIAN);
        int magic = buf.getInt();
        if (magic != MAGIC)
            return false;
        short version = buf.getShort();
        // Legacy: magic khớp nhưng version không phải 1 (thường là 256 do 0x01 + 0x00)
        return version != VERSION;
    }
}
