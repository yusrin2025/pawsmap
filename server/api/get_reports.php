<?php
/**
 * GET /api/get_reports.php[?category=Needs%20Help][&limit=200]
 * Response: JSON { success, count, reports: [ {id, username, category, description,
 *                  latitude, longitude, location_name, created_at} ] }
 * The Android app draws one marker per report from this list (no hard-coded markers).
 */
require __DIR__ . '/../helpers.php';
require __DIR__ . '/../db.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    header('Allow: GET');
    json_response(405, ['success' => false, 'message' => 'Use GET to list reports.']);
}

$limit = filter_var($_GET['limit'] ?? 200, FILTER_VALIDATE_INT, ['options' => ['min_range' => 1, 'max_range' => 500]]);
if ($limit === false) {
    $limit = 200;
}
$category = $_GET['category'] ?? '';

try {
    $sql = 'SELECT id, username, category, description, latitude, longitude, location_name, created_at
            FROM reports';
    $params = [];
    if (in_array($category, PAWS_CATEGORIES, true)) {
        $sql .= ' WHERE category = :category';
        $params[':category'] = $category;
    }
    $sql .= ' ORDER BY created_at DESC, id DESC LIMIT ' . (int) $limit;   // $limit is a validated integer

    $stmt = db()->prepare($sql);
    $stmt->execute($params);

    $reports = [];
    foreach ($stmt as $row) {
        $reports[] = [
            'id'            => (int) $row['id'],
            'username'      => $row['username'],
            'category'      => $row['category'],
            'description'   => $row['description'],
            'latitude'      => (float) $row['latitude'],
            'longitude'     => (float) $row['longitude'],
            'location_name' => $row['location_name'],
            'created_at'    => $row['created_at'],
        ];
    }
    json_response(200, ['success' => true, 'count' => count($reports), 'reports' => $reports]);
} catch (Throwable $e) {
    error_log('PawsMap get_reports: ' . $e->getMessage());
    json_response(500, ['success' => false, 'message' => 'Server error. Please try again later.']);
}
