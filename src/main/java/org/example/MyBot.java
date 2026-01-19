package org.example;

import org.example.admin.AdminHandler;
import org.example.db.DBHelper;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.*;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.api.objects.webapp.WebAppInfo;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MyBot extends TelegramLongPollingBot {
    private final String botToken = "7733056263:AAEotbClBCAoSC2sgaCNJxlz-6XCTfXW3LM"; // Token
    private final String botUsername = "@sidemath_bot";

    private final DBHelper dbHelper = new DBHelper();
    private final AdminHandler adminHandler;
    private final Map<Long, UserState> userStates = new HashMap<>();

    public MyBot() {
        this.adminHandler = new AdminHandler(7292882679L, dbHelper); // Admin chat ID
    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage()) {
            Message message = update.getMessage();

            // Log qilish
            System.out.println("Received message in chat ID: " + message.getChatId() +
                    " | Chat type: " + message.getChat().getType() +
                    " | Text: " + (message.hasText() ? message.getText() : "No text"));

            if (message.getWebAppData() != null) {
                handleWebAppData(message);
                return;
            }

            if (message.hasText() && message.getText().equals("/id")) {
                sendMessage(message.getChatId(), "Chat ID: " + message.getChatId());
            }

            handleMessage(message);
        } else if (update.hasCallbackQuery()) {
            adminHandler.handleCallback(this, update.getCallbackQuery());
        }
    }



    private void handleMessage(Message message) {
        long chatId = message.getChatId();
        UserState state = userStates.getOrDefault(chatId, UserState.DEFAULT);

        if (state == UserState.WAITING_PHONE) {
            if (message.hasContact() || message.hasText()) {
                handlePhoneInput(message, chatId);
            }
            return;
        }

        if (state == UserState.WAITING_CHECK) {
            if (message.hasPhoto()) {
                handlePhotoCheck(message, chatId);
            } else if (message.hasText() && message.getText().equals("/chek")) {
                handleCheckCommand(chatId);
            }
            return;
        }

        if (message.hasText()) {
            String text = message.getText();

            switch (text) {
                case "/start" -> handleStartCommand(message, chatId);
                case "🛒 Akkaunt sotib olish" -> handleBuyAccountRequest(chatId);
                case "/chek" -> handleCheckCommand(chatId);

                default -> handleMainMenuButtons(chatId, text);

            }
        }
    }

    private void handleStartCommand(Message message, long chatId) {
        boolean isPrivate = message.getChat().isUserChat();

        String fullName = message.getFrom().getFirstName() +
                (message.getFrom().getLastName() != null ? " " + message.getFrom().getLastName() : "");

        String username = message.getFrom().getUserName() != null
                ? message.getFrom().getUserName()
                : "yo'q";

        dbHelper.saveUser(chatId, username, fullName);

        if (isPrivate) {
            // ✅ FAQAT PRIVATE CHATDA WEB APP
            sendMessage(chatId, """
                🌟 <b>Xush kelibsiz!</b> 🌟
                
                Kerakli boʻlimni tanlang 👇
                """, getMainKeyboard());
        } else {
            // ❌ GURUHDA ODDIY XABAR
            sendMessage(chatId, """
                👋 Salom!
                
                Bot bilan ishlash uchun menga shaxsiy chatga yozing:
                👉 @sidemath_bot
                """);
        }

        userStates.put(chatId, UserState.DEFAULT);
    }

    private void handleBuyAccountRequest(long chatId) {
        sendMessage(chatId, """
                📞 <b>Telefon raqam kerak!</b>
                
                Iltimos, raqamingizni quyidagi tugma orqali ulashing yoki matn sifatida kiriting.
                """, getShareContactKeyboard());
        userStates.put(chatId, UserState.WAITING_PHONE);
    }

    private void handlePhoneInput(Message message, long chatId) {
        String phone;

        if (message.hasContact()) {
            phone = message.getContact().getPhoneNumber();
        } else {
            phone = message.getText().trim();

            // Oddiy tekshiruv
            if (!phone.matches("^[+\\d]{10,15}$")) {
                sendMessage(chatId, """
                        ❌ <b>Noto'g'ri raqam!</b>
                        
                        Iltimos, raqamni +998901234567 shaklida kiriting yoki tugma orqali ulashing.
                        """);
                return;
            }
        }

        dbHelper.updatePhone(chatId, phone);

        sendMessage(chatId, """
                ✅ <b>Rahmat!</b> Telefoningiz saqlandi: <code>%s</code>
                
                💳 <b>Toʻlov vaqti keldi!</b>
                
                🏦 Karta raqami: <code>1234 5678 9012 3456</code>
                👤 Karta egasi: Ahmadjanov Temurbek
                💰 Narxi: 15 000 soʻm 
                
                Toʻlov qilgach, quyidagi buyrugʻni yuboring:
                👉 <b>/chek</b> — va chek rasmini yuklang
                """.formatted(phone));

        userStates.put(chatId, UserState.WAITING_CHECK);
    }

    private void handleCheckCommand(long chatId) {
        if (userStates.getOrDefault(chatId, UserState.DEFAULT) == UserState.WAITING_CHECK) {
            sendMessage(chatId, """
                    📸 <b>Chek rasmini yuboring!</b>
                    
                    ⚠️ Rasm aniq boʻlsin, toʻlov maʼlumotlari koʻrinsin.
                    """);
        } else {
            sendMessage(chatId, """
                    ⚠️ <b>Hali toʻlov jarayoni boshlanmagan</b>
                    
                    Akkaunt sotib olish uchun quyidagi tugmani bosing 👇
                    """, getMainKeyboard());
        }
    }

    private void handlePhotoCheck(Message message, long chatId) {
        String photoFileId = message.getPhoto().get(message.getPhoto().size() - 1).getFileId();
        Map<String, String> userInfo = dbHelper.getUserInfo(chatId);

        adminHandler.sendToAdmin(this, chatId, photoFileId, userInfo);

        sendMessage(chatId, """
                ✅ <b>Chek muvaffaqiyatli yuborildi!</b>
                
                ⏳ Soʻrovingiz admin tomonidan koʻrib chiqilmoqda.
                Odatda 5–30 daqiqada javob keladi.
                
                📩 Yangiliklarni kutib turing...
                """);

        userStates.put(chatId, UserState.DEFAULT);
    }

    private void handleMainMenuButtons(long chatId, String text) {
        String response;
        switch (text) {
            case "Aloqa uchun" -> response = """
                    📞 <b>Aloqa</b>
                    
                    Admin: @admin_username
                    Yordam kerak boʻlsa yozing!
                    """;
            case "Qisqa Test" -> response = """
                    🧩 <b>Qisqa test</b>
                    
                    Hozircha tayyor emas... Tez orada qoʻshiladi! 🚀
                    """;
            case "Biz haqimizda" -> response = """
                    ℹ️ <b>Biz haqimizda</b>
                    
                    Biz – sifatli va ishonchli akkauntlar sotuvchi botmiz!
                    ⚡ Tez | 🔒 Xavfsiz | 💸 Arzon
                    """;
            default -> response = "❓ Nomaʼlum buyruq. Asosiy menyudan tanlang.";
        }
        sendMessage(chatId, response);
    }

    private void sendMessage(long chatId, String text) {
        sendMessage(chatId, text, null);
    }

    private void sendMessage(long chatId, String text, ReplyKeyboardMarkup keyboard) {
        SendMessage sm = new SendMessage();
        sm.setChatId(String.valueOf(chatId));
        sm.setText(text);
        sm.setParseMode("HTML");  // Emoji va formatlash uchun
        if (keyboard != null) {
            sm.setReplyMarkup(keyboard);
        }

        try {
            execute(sm);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private ReplyKeyboardMarkup getMainKeyboard() {
        ReplyKeyboardMarkup markup = new ReplyKeyboardMarkup();
        markup.setResizeKeyboard(true);

        List<KeyboardRow> keyboard = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();

        KeyboardButton contactButton = new KeyboardButton("📞 Aloqa uchun");
        contactButton.setWebApp(new WebAppInfo("https://shifttrio.github.io/contact-form/"));
        row1.add(contactButton);


        KeyboardButton testButton = new KeyboardButton("🧩 Qisqa Test");
        testButton.setWebApp(new WebAppInfo("https://shifttrio.github.io/sidemath/"));
        row1.add(testButton);

        keyboard.add(row1);

        KeyboardRow row2 = new KeyboardRow();

        KeyboardButton aboutButton = new KeyboardButton("ℹ️ Biz haqimizda");
        aboutButton.setWebApp(new WebAppInfo("https://your-about-website.com"));
        row2.add(aboutButton);

        row2.add("🛒 Akkaunt sotib olish");

        keyboard.add(row2);

        markup.setKeyboard(keyboard);
        return markup;
    }
    private ReplyKeyboardMarkup getShareContactKeyboard() {
        ReplyKeyboardMarkup markup = new ReplyKeyboardMarkup();
        markup.setResizeKeyboard(true);
        markup.setOneTimeKeyboard(true);

        KeyboardRow row = new KeyboardRow();
        KeyboardButton button = new KeyboardButton("📱 Telefon raqamni ulashish");
        button.setRequestContact(true);
        row.add(button);

        List<KeyboardRow> keyboard = new ArrayList<>();
        keyboard.add(row);
        markup.setKeyboard(keyboard);
        return markup;
    }

    private void handleWebAppData(Message message) {
        long chatId = message.getChatId();
        String json = message.getWebAppData().getData();

        long GROUP_ID = -5053961658L; // 🔴 O'ZGARTIRING

        try {
            org.json.JSONObject obj = new org.json.JSONObject(json);

            String text = """
                📩 <b>Yangi aloqa xabari</b>

                👤 Ism: %s
                📞 Telefon: %s
                📧 Email: %s
                💬 Xabar:
                %s

                🆔 User ID: %d
                """.formatted(
                    obj.optString("name"),
                    obj.optString("phone"),
                    obj.optString("email"),
                    obj.optString("message"),
                    chatId
            );

            sendMessage(GROUP_ID, text);
            sendMessage(chatId, "✅ Xabaringiz qabul qilindi!");

        } catch (Exception e) {
            sendMessage(chatId, "❌ Xatolik yuz berdi!");
            e.printStackTrace();
        }
    }

}