# مِنصّة — Windows Desktop
تطبيق Java Swing عربي RTL بهوية Glassmorphism داكنة. يتطلب Java 21 وMaven.
## تشغيل الخادم
من مجلد backend: `mvn spring-boot:run`
قاعدة البيانات SQLite في `backend/data/menassa.db` ويمكن تحديد مسار دائم عبر DB_URL.
## بناء تطبيق ويندوز
من مجلد desktop: `mvn package` ثم شغّل `java -jar target/menassa-desktop-1.0.0.jar`.
لتغيير عنوان API: `java -Dmenassa.api=https://your-api.example.com -jar target/menassa-desktop-1.0.0.jar`.
