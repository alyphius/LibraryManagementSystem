# Library Management System
Native Android app (Kotlin, Jetpack Compose, MVVM) + PHP 8 REST API + MySQL, running on XAMPP.

```
LibraryManagementSystem/
├── database/library_management_system.sql   ← import this first
├── LibraryAPI/                              ← copy to C:\xampp\htdocs\LibraryAPI
└── AndroidApp/                              ← open this folder in Android Studio
```

## 1. Backend (XAMPP)
1. Start **Apache** and **MySQL** in the XAMPP Control Panel.
2. Copy the `LibraryAPI` folder to `C:\xampp\htdocs\LibraryAPI`.
3. Open http://localhost/phpmyadmin → **Import** → choose `database/library_management_system.sql` → Go
   (creates the `library_management_system` database, 14 tables, sample data).
4. **Copy the book files** so the sample books can be opened (adjust the source path if needed):
   ```bat
   mkdir C:\xampp\htdocs\LibraryAPI\uploads\books
   copy "C:\Users\ITLab5\Desktop\allfiles\*.*" C:\xampp\htdocs\LibraryAPI\uploads\books\
   ```
   File names must match: `Programming.pdf`, `Python Programming.pdf`, `Networking.pdf`, `Database Systems.pdf`,
   `Software Engineering.pdf`, `Mathematics.pdf`, `Artificial Intelligence.pdf`.
   Any other file type (.pptx, .docx, .py, .cpp …) can be attached from the app: *Books → Add/Edit book → Attach book file*.
5. In `C:\xampp\php\php.ini` raise `upload_max_filesize = 64M` and `post_max_size = 64M`, then restart Apache.
6. DB credentials (XAMPP default: user `root`, empty password) are in `LibraryAPI/config/database.php`
   (or env vars `LMS_DB_*`). They never appear in the Android app.
7. Check: http://localhost/LibraryAPI/health → `{"success":true,...,"database":"connected"}`

If URLs return 404, enable `mod_rewrite` and set `AllowOverride All` for htdocs in `httpd.conf`.

## 2. Android app
1. Android Studio → **Open** → select the `AndroidApp` folder → let Gradle sync
   (Android Studio downloads Gradle 8.9 from `gradle-wrapper.properties`; accept any AGP/Gradle upgrade prompt).
2. Emulator → XAMPP works out of the box (`http://10.0.2.2/LibraryAPI/`).
   To change it add to `local.properties`: `LMS_BASE_URL=http://192.168.1.20/LibraryAPI/`
   and add that IP in `app/src/main/res/xml/network_security_config.xml` (HTTP is allowed **only** for 10.0.2.2/localhost/127.0.0.1).
   Production: use an `https://` URL.
3. Run ▶. Package: `com.workineh.librarymanagement`. minSdk 24, target/compile SDK 35.

## 3. Sample accounts — CHANGE BEFORE ANY REAL USE
| Role | Email | Password |
|---|---|---|
| Administrator | admin@library.test | Admin@12345 |
| Librarian | librarian@library.test | Librarian@12345 |
| Member | member1@library.test (also member2, member3) | Member@12345 |

Change them: log in → *Profile → Change password*, or administrators can reset staff passwords in *Manage → Staff Accounts*
and librarians can set member passwords in *Members → Edit*. From the command line:
`php tools/hash_password.php "NewPass123"` then
`UPDATE users SET password_hash='<hash>' WHERE email='admin@library.test';`

## 4. Roles (enforced on the PHP server — 401 missing/invalid token, 403 wrong role)
* **Administrator**: everything, plus staff accounts and system settings (fine rate, loan days, limits).
* **Librarian**: books, categories, authors, publishers, members, issue/return, fines & payments, reports.
* **Member**: browse/search books, own borrowings/history/fines, profile. A member can open a book's digital file only while the book is on loan to them.

## 5. API summary (JSON: `{success, message, data}`)
`GET /health` · `POST /auth/register|login|logout|forgot-password|reset-password|change-password` · `GET /auth/me` · `PUT /auth/profile`
`GET /dashboard` · `CRUD /categories|authors|publishers|members|books` · `GET /departments` · `POST /books/{id}/cover|file` · `GET /books/{id}/download`
`GET|POST /borrowings` · `POST /returns` · `GET /fines` · `POST /fines/{id}/pay` · `GET|PUT /settings` · `GET /reports/summary?from=&to=&category_id=`
`CRUD /users` (administrators only). Lists support `search`, filters, `page`, `per_page`.

Password reset: there is no mail server on XAMPP, so while `debug` is on the API returns the 6-digit code in the response (and logs it); set `LMS_DEBUG=0` for production and connect a mailer.

## 6. Manual test checklist
Health → register → login → list books → add/edit/delete a book (with cover + file) → issue a book → return it →
make a book overdue (`UPDATE borrowings SET due_date = DATE_SUB(CURDATE(), INTERVAL 5 DAY) WHERE id = 1;`) → check Fines → record payment → Reports → logout.

## 7. Notes
* Fine = overdue days × daily rate; fines are created/updated automatically for overdue loans and finalised on return.
* Issue/return use MySQL transactions with row locks, so inventory (total/available/borrowed) stays consistent.
* The Room database caches the catalog so the book list still shows when the server is unreachable.
* Currency label is `currency` in `res/values/strings.xml` (default ETB).
