<?php
// Izinkan akses dari mana saja (CORS)
header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, POST, PUT, DELETE, PATCH, OPTIONS");
header("Access-Control-Allow-Headers: *");
header("Content-Type: application/json");

// Jika request method adalah OPTIONS (pre-flight CORS), langsung kembalikan OK
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit();
}

// 1. Ambil Method
$method = $_SERVER['REQUEST_METHOD'];

// 2. Ambil semua Headers yang dikirim
$headers = getallheaders();

// 3. Ambil raw body (contoh: JSON yang dikirim via body)
$rawBody = file_get_contents('php://input');
$parsedBody = json_decode($rawBody, true) ?? $rawBody;

// 4. Ambil query parameter (URL parameter)
$queryParams = $_GET;

// Susun response data sebagai bukti bahwa data berhasil diterima
$responseData = [
    "status" => "success",
    "message" => "Tukang Pos berhasil mengirim paket!",
    "received_data" => [
        "method" => $method,
        "headers" => $headers,
        "query_params" => $queryParams,
        "body" => $parsedBody
    ],
    "timestamp" => date("Y-m-d H:i:s")
];

// ----- TAMBAHAN UNTUK LOGGING -----
// Tulis data ini ke file teks agar Anda bisa melihatnya di sisi server
$logEntry = "=================================================\n";
$logEntry .= "Waktu Masuk : " . $responseData["timestamp"] . "\n";
$logEntry .= "Method      : " . $method . "\n";
$logEntry .= "Headers     : " . print_r($headers, true);
$logEntry .= "Body        : " . print_r($parsedBody, true) . "\n";
$logEntry .= "=================================================\n\n";

file_put_contents('request_log.txt', $logEntry, FILE_APPEND);
// ----------------------------------

// Kirim balik sebagai JSON
$jsonResponse = json_encode($responseData, JSON_PRETTY_PRINT);
header("Content-Length: " . strlen($jsonResponse));
header("Connection: close");
echo $jsonResponse;
?>
