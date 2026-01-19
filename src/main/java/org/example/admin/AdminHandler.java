package org.example.admin;

import org.example.db.DBHelper;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminHandler {
    private final long adminChatId;
    private final DBHelper dbHelper;
    private final SecureRandom random = new SecureRandom();

    public AdminHandler(long adminChatId, DBHelper dbHelper) {
        this.adminChatId = adminChatId;
        this.dbHelper = dbHelper;
    }

    public void sendToAdmin(AbsSender sender, long userChatId, String photoFileId, Map<String, String> userInfo) {
        String messageText = """
                🆕 Yangi akkaunt so'rovi
                
                👤 Ism: %s
                🏷 Username: @%s
                📞 Telefon: %s
                🆔 Chat ID: %d
                📸 Chek: quyida
                """.formatted(
                userInfo.get("full_name"),
                userInfo.get("username"),
                userInfo.get("phone"),
                userChatId
        );

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        List<InlineKeyboardButton> row = new ArrayList<>();

        InlineKeyboardButton accept = new InlineKeyboardButton("✅ Qabul qilish");
        accept.setCallbackData("accept_" + userChatId);
        row.add(accept);

        InlineKeyboardButton reject = new InlineKeyboardButton("❌ Rad etish");
        reject.setCallbackData("reject_" + userChatId);
        row.add(reject);

        rows.add(row);
        markup.setKeyboard(rows);

        SendPhoto sendPhoto = new SendPhoto();
        sendPhoto.setChatId(String.valueOf(adminChatId));
        sendPhoto.setPhoto(new InputFile(photoFileId));
        sendPhoto.setCaption(messageText);
        sendPhoto.setReplyMarkup(markup);

        try {
            sender.execute(sendPhoto);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    public void handleCallback(AbsSender sender, CallbackQuery callbackQuery) {
        String data = callbackQuery.getData();
        long userChatId = Long.parseLong(data.split("_")[1]);
        Map<String, String> userInfo = dbHelper.getUserInfo(userChatId);

        if (data.startsWith("accept_")) {
            String baseName = generateBaseName(userInfo.get("full_name"), userInfo.get("username"));
            String uniqueUsername = generateUniqueUsernameBasedOn(baseName);
            String password = generateStrongPassword();

            dbHelper.saveGeneratedAccount(userChatId, uniqueUsername, password);
            SendMessage userMsg = new SendMessage();
            userMsg.setChatId(String.valueOf(userChatId));
            userMsg.setParseMode("HTML");
            userMsg.setText("""
                    🎉 <b>Tabriklayman! To'lovingiz tasdiqlandi!</b>
                    
                    Sizning yangi akkauntingiz tayyor:
                    
                    👤 <b>Username:</b> <code>%s</code>
                    🔑 <b>Parol:</b> <code>%s</code>
                    
                    📅 <b>Muddat:</b> 30 kun (1 oy)
                    ⏰ <b>Tugash sanasi:</b> %s
                    
                    ⚠️ Ma'lumotlarni saqlang va hech kimga bermang!
                    ⚠️ Account faqat bitta qurilma uchun!
                    ⚠️ Muddat o'tgach, akkaunt ishlamay qoladi!
                    """.formatted(
                    uniqueUsername,
                    password,
                    java.time.LocalDateTime.now().plusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
            ));
            SendMessage adminMsg = new SendMessage();
            adminMsg.setChatId(String.valueOf(adminChatId));
            adminMsg.setText("""
        ✅ So'rov qabul qilindi
        👤 Username: %s
        🆔 User: %d
        📅 Muddat: 30 kun (tugash: %s)
        """.formatted(
                    uniqueUsername,
                    userChatId,
                    LocalDateTime.now().plusDays(30).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            ));

            try {
                sender.execute(userMsg);
                sender.execute(adminMsg);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }

        } else if (data.startsWith("reject_")) {
            SendMessage userMsg = new SendMessage();
            userMsg.setChatId(String.valueOf(userChatId));
            userMsg.setText("❌ Kechirasiz, to'lov tasdiqlanmadi. Qayta urinib ko'ring yoki admin bilan bog'laning.");

            SendMessage adminMsg = new SendMessage();
            adminMsg.setChatId(String.valueOf(adminChatId));
            adminMsg.setText("❌ Rad etildi: " + userChatId);

            try {
                sender.execute(userMsg);
                sender.execute(adminMsg);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }

    private String generateBaseName(String fullName, String tgUsername) {
        String base;
        if (tgUsername != null && !tgUsername.equals("yo'q") && !tgUsername.isEmpty()) {
            base = tgUsername.replace("@", "").toLowerCase();
        } else {
            base = fullName.toLowerCase()
                    .replace(" ", "_")
                    .replaceAll("[^a-z_]", "");
        }
        return base.isEmpty() ? "user" : base;
    }

    private String generateUniqueUsernameBasedOn(String base) {
        String username;
        int counter = 0;
        do {
            String suffix = counter == 0 ? "" : String.valueOf(counter);
            username = (base + suffix).toLowerCase();
            if (username.length() > 20) {
                username = username.substring(0, 20);
            }
            counter++;
        } while (dbHelper.isUsernameExists(username) && counter < 10000); // xavfsizlik
        return username;
    }

    private String generateStrongPassword() {
        String lower = "abcdefghijklmnopqrstuvwxyz";
        String upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        String digits = "0123456789";
        String special = "!@#$%^&*";

        StringBuilder sb = new StringBuilder();
        sb.append(lower.charAt(random.nextInt(lower.length())));
        sb.append(upper.charAt(random.nextInt(upper.length())));
        sb.append(digits.charAt(random.nextInt(digits.length())));
        sb.append(special.charAt(random.nextInt(special.length())));

        String all = lower + upper + digits + special;
        for (int i = 4; i < 14; i++) {
            sb.append(all.charAt(random.nextInt(all.length())));
        }

        // Aralashtirish
        char[] arr = sb.toString().toCharArray();
        for (int i = arr.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char temp = arr[i];
            arr[i] = arr[j];
            arr[j] = temp;
        }
        return new String(arr);
    }
}