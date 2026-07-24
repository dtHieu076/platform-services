/**
 * Script tự động khôi phục tiếng Việt bị lỗi mã hóa (Mojibake) trong dự án.
 * Cách chạy: node fix-mojibake.js
 */

const fs = require('fs');
const path = require('path');

const mojibakeFixes = {
    'src/app/core/utils/case-converter.ts': [
        { from: /Chuyá»ƒn/g, to: "Chuyển" },
        { from: /vÃ  ngÆ°á»£c láº¡i/g, to: "và ngược lại" },
        { from: /DÃ¹ng á»ƒ/g, to: "Dùng ở" },
        { from: /Ä‘á»ƒ convert giá»¯a/g, to: "để convert giữa" }
    ],
    'src/app/core/utils/slugify.ts': [
        { from: /Chuyá»ƒn/g, to: "Chuyển" },
        { from: /thÃ¢n thiá»‡n/g, to: "thân thiện" },
        { from: /Bá»\s+dáº¥u tiáº¿ng Viá»‡t/g, to: "Bỏ dấu tiếng Việt" },
        { from: /Thay kÃ½ tá»± khÃ´ng pháº£i/g, to: "Thay ký tự không phải" },
        { from: /báº±ng/g, to: "bằng" },
        { from: /2 Ä‘áº§u/g, to: "2 đầu" }
    ],
    'src/app/features/user/team/data-access/team.facade.ts': [
        { from: /Facade duy nháº¥t Ä‘á»ƒ/g, to: "Facade duy nhất để" },
        { from: /tÆ°Æ¡ng tÃ¡c vá»›i/g, to: "tương tác với" },
        { from: /TÃªn method cÃ³ Ã½ nghÄ©a \(khÃ´ng pháº£i/g, to: "Tên method có ý nghĩa (không phải" },
        { from: /State báº±ng signal \(khÃ´ng NgRx\)/g, to: "State bằng signal (không NgRx)" }
    ],
    'src/app/features/user/team/data-access/team.mapper.ts': [
        { from: /Chuyá»ƒn Ä‘á»•i giá»¯a/g, to: "Chuyển đổi giữa" },
        { from: /vÃ /g, to: "và" },
        { from: /API dÃ¹ng/g, to: "API dùng" },
        { from: /tá»«/g, to: "từ" },
        { from: /Ä Ã£ Ä‘Æ°á»£c/g, to: "đã được" },
        { from: /Ä‘Ã£/g, to: "đã" },
        { from: /Ä‘Æ°á»£c/g, to: "được" }
    ],
    'src/app/features/user/team/data-access/team.model.ts': [
        { from: /cá»§a Team â€”/g, to: "của Team —" },
        { from: /Ä‘á»™c láº­p vá»›i/g, to: "độc lập với" }
    ],
    'src/app/share/pipes/date-relative.pipe.ts': [
        { from: /"vá»«a xong"/g, to: '"vừa xong"' },
        { from: /"trong chá»‘c lÃ¡t"/g, to: '"trong chốc lát"' },
        { from: /"trÆ°á»›c"/g, to: '"trước"' },
        { from: /"trong"/g, to: '"trong"' },
        { from: /"phÃºt"/g, to: '"phút"' },
        { from: /"giá» "/g, to: '"giờ"' },
        { from: /"ngÃ y"/g, to: '"ngày"' },
        { from: /"thÃ¡ng"/g, to: '"tháng"' },
        { from: /"nÄƒm"/g, to: '"năm"' }
    ]
};

// Danh sách các file interface chung có mẫu lỗi giống nhau
const interfaceFiles = [
    'src/app/features/audit/audit-log-list/types/audit-log-list.interface.ts',
    'src/app/features/report/reports/types/reports.interface.ts',
    'src/app/features/system/alerting-settings/types/alerting-settings.interface.ts',
    'src/app/features/system/auth-settings/types/auth-settings.interface.ts',
    'src/app/features/system/system-logs/types/system-logs.interface.ts',
    'src/app/features/system/system-settings/types/system-settings.interface.ts',
    'src/app/features/system/webhook-list/types/webhook-list.interface.ts',
    'src/app/features/task/task-list/types/task-list.interface.ts',
    'src/app/features/topic/topic-list/types/topic-list.interface.ts'
];

interfaceFiles.forEach(file => {
    mojibakeFixes[file] = [
        {
            from: /\/\/ Ä á»‹nh nghÄ©a DTO, Request\/Response body Ä‘áº·c thÃ¹ cho ([\w-]+) táº¡i Ä‘Ã¢y/g,
            to: "// Định nghĩa DTO, Request/Response body đặc thù cho $1 tại đây"
        }
    ];
});

function fixMojibake() {
    console.log('--- KHỞI ĐỘNG TIẾN TRÌNH KHÔI PHỤC TIẾNG VIỆT BỊ LỖI ---');
    let fixedCount = 0;

    for (const [filePath, rules] of Object.entries(mojibakeFixes)) {
        const fullPath = path.resolve(__dirname, filePath);

        if (!fs.existsSync(fullPath)) {
            continue;
        }

        try {
            let content = fs.readFileSync(fullPath, 'utf8');
            let modified = false;

            for (const rule of rules) {
                if (rule.from.test(content)) {
                    content = content.replace(rule.from, rule.to);
                    modified = true;
                }
            }

            if (modified) {
                fs.writeFileSync(fullPath, content, 'utf8');
                console.log(`✅ Khôi phục tiếng Việt thành công: ${filePath}`);
                fixedCount++;
            }
        } catch (err) {
            console.error(`❌ Gặp lỗi khi xử lý file ${filePath}:`, err.message);
        }
    }

    console.log(`\n--- HOÀN THÀNH: Đã khôi phục thành công ${fixedCount} file ---`);
}

fixMojibake();