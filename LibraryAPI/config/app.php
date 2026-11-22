<?php
// Application settings. Override with environment variables in production.
return [
    'debug'            => (getenv('LMS_DEBUG') ?: '1') === '1',   // set LMS_DEBUG=0 in production
    'timezone'         => getenv('LMS_TZ') ?: 'Africa/Addis_Ababa',
    'token_ttl_hours'  => 24,           // normal login
    'remember_ttl_days'=> 30,           // "remember me"
    'reset_ttl_minutes'=> 15,
    // Online fine payment. mode: 'sandbox' = built-in DEMO checkout (no money moves), 'chapa' = real Chapa checkout
    // (Telebirr, CBE Birr, M-Pesa, banks...). For chapa put your SECRET key in env LMS_CHAPA_SECRET or below.
    'payment' => [
        'mode'         => getenv('LMS_PAY_MODE') ?: 'sandbox',
        'chapa_secret' => getenv('LMS_CHAPA_SECRET') ?: '',
        'currency'     => 'ETB',
    ],
    'max_upload_mb'    => 50,
    'upload_dir'       => dirname(__DIR__) . '/uploads',
    'allowed_cover_ext'=> ['jpg', 'jpeg', 'png', 'webp'],
    // Book files: every normal document / source-code extension. Executable & server-side script types are NOT allowed.
    'allowed_file_ext' => ['pdf','ppt','pptx','doc','docx','xls','xlsx','txt','md','rtf','epub','csv','zip','rar','7z',
                           'py','cpp','c','h','java','kt','js','ts','html','css','sql','json','xml','cs','go','rs','ipynb','mp4','mp3'],
];