<?php
/**
 * POST /api/add_report.php
 * Form fields: username, category, description, latitude, longitude, location_name (optional), device_info (optional)
 * The User-Agent header is stored automatically.
 * Response: JSON { success, message, id? , errors? }
 */
require __DIR__ . '/../helpers.php';
require __DIR__ . '/../db.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    json_response(405, ['success' => false, 'message' => 'Use POST to submit a report.']);
}

$username    = clean_text($_POST['username']    ?? '', 30);
$category    = clean_text($_POST['category']    ?? '', 20);
$description = clean_text($_POST['description'] ?? '', 500);
$location    = clean_text($_POST['location_name'] ?? '', 150);
$device      = clean_text($_POST['device_info'] ?? '', 200);
$userAgent   = clean_text($_SERVER['HTTP_USER_AGENT'] ?? '', 255);
$lat         = $_POST['latitude']  ?? '';
$lng         = $_POST['longitude'] ?? '';

$errors = [];

if (mb_strlen($username) < 2) {
    $errors['username'] = 'Name must be 2-30 characters.';
}
if (!in_array($category, PAWS_CATEGORIES, true)) {
    $errors['category'] = 'Category must be Needs Help, Feeding Spot or Up for Adoption.';
}
if (mb_strlen($description) < 10) {
    $errors['description'] = 'Description must be 10-500 characters.';
}
if (!is_numeric($lat) || (float) $lat < -90 || (float) $lat > 90) {
    $errors['latitude'] = 'Latitude must be a number between -90 and 90.';
}
if (!is_numeric($lng) || (float) $lng < -180 || (float) $lng > 180) {
    $errors['longitude'] = 'Longitude must be a number between -180 and 180.';
}

if ($errors) {
    json_response(400, [
        'success' => false,
        'message' => reset($errors),
        'errors'  => $errors,
    ]);
}

try {
    $stmt = db()->prepare(
        'INSERT INTO reports
            (username, category, description, latitude, longitude, location_name, device_info, user_agent, created_at)
         VALUES
            (:username, :category, :description, :lat, :lng, :location, :device, :ua, :created)'
    );
    $stmt->execute([
        ':username'    => $username,
        ':category'    => $category,
        ':description' => $description,
        ':lat'         => round((float) $lat, 6),
        ':lng'         => round((float) $lng, 6),
        ':location'    => $location,
        ':device'      => $device,
        ':ua'          => $userAgent,
        ':created'     => date('Y-m-d H:i:s'),
    ]);
    json_response(201, [
        'success' => true,
        'message' => 'Report saved. Thank you for helping!',
        'id'      => (int) db()->lastInsertId(),
    ]);
} catch (Throwable $e) {
    error_log('PawsMap add_report: ' . $e->getMessage());
    json_response(500, ['success' => false, 'message' => 'Server error. Please try again later.']);
}
