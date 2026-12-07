<?php
/**
 * PawsMap - web page listing every report with all required fields:
 * username, date/time, user-agent/device, location + GPS, category, description.
 */
require __DIR__ . '/helpers.php';
require __DIR__ . '/db.php';

$filter = $_GET['category'] ?? '';
if (!in_array($filter, PAWS_CATEGORIES, true)) {
    $filter = '';
}

$rows = [];
$counts = array_fill_keys(PAWS_CATEGORIES, 0);
$error = '';

try {
    foreach (db()->query('SELECT category, COUNT(*) AS n FROM reports GROUP BY category') as $c) {
        $counts[$c['category']] = (int) $c['n'];
    }
    if ($filter !== '') {
        $stmt = db()->prepare('SELECT * FROM reports WHERE category = :c ORDER BY created_at DESC, id DESC LIMIT 500');
        $stmt->execute([':c' => $filter]);
    } else {
        $stmt = db()->query('SELECT * FROM reports ORDER BY created_at DESC, id DESC LIMIT 500');
    }
    $rows = $stmt->fetchAll();
} catch (Throwable $e) {
    error_log('PawsMap index: ' . $e->getMessage());
    $error = 'Could not load reports. Check config.php and that the database schema was imported.';
}

// Symbol + class per category so the meaning never depends on colour alone.
$badge = [
    'Needs Help'      => ['sym' => '&#9650;', 'cls' => 'help'],   // triangle
    'Feeding Spot'    => ['sym' => '&#9679;', 'cls' => 'feed'],   // circle
    'Up for Adoption' => ['sym' => '&#9829;', 'cls' => 'adopt'],  // heart
];
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>PawsMap - All Reports</title>
<style>
    :root { --blue:#005a8c; --help:#b34700; --feed:#0072b2; --adopt:#9c4f7e; --bg:#fff8f0; --ink:#1b1b1f; --line:#d9cfc4; }
    * { box-sizing: border-box; }
    body { margin:0; font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; background:var(--bg); color:var(--ink); }
    header { background:var(--blue); color:#fff; padding:16px 20px; }
    header h1 { margin:0; font-size:1.5rem; }
    header p { margin:4px 0 0; opacity:.9; }
    main { padding:16px 20px 40px; }
    .summary { display:flex; flex-wrap:wrap; gap:10px; margin:0 0 14px; }
    .summary a { text-decoration:none; color:var(--ink); background:#fff; border:2px solid var(--line); border-radius:10px; padding:8px 14px; }
    .summary a.active { border-color:var(--blue); font-weight:700; }
    .badge { display:inline-block; border-radius:999px; padding:2px 10px; color:#fff; font-weight:600; white-space:nowrap; }
    .badge.help { background:var(--help); } .badge.feed { background:var(--feed); } .badge.adopt { background:var(--adopt); }
    .wrap { overflow-x:auto; background:#fff; border:1px solid var(--line); border-radius:10px; }
    table { border-collapse:collapse; width:100%; min-width:900px; }
    th, td { padding:10px 12px; text-align:left; vertical-align:top; border-bottom:1px solid var(--line); font-size:.92rem; }
    th { background:#f1e8de; position:sticky; top:0; }
    td.desc { min-width:240px; white-space:pre-wrap; word-break:break-word; }
    td.ua { max-width:260px; word-break:break-word; color:#4a4f57; font-size:.82rem; }
    .error { background:#fff0e0; border:2px solid var(--help); border-radius:10px; padding:12px 16px; }
    .empty { padding:24px; text-align:center; color:#4a4f57; }
    footer { padding:0 20px 24px; color:#4a4f57; font-size:.85rem; }
</style>
</head>
<body>
<header>
    <h1>PawsMap &ndash; All Reports</h1>
    <p>Community stray animal reports from the PawsMap Android app</p>
</header>
<main>
    <div class="summary">
        <a href="?" class="<?= $filter === '' ? 'active' : '' ?>">All (<?= array_sum($counts) ?>)</a>
        <?php foreach (PAWS_CATEGORIES as $cat): ?>
            <a href="?category=<?= h(urlencode($cat)) ?>" class="<?= $filter === $cat ? 'active' : '' ?>">
                <span class="badge <?= $badge[$cat]['cls'] ?>"><?= $badge[$cat]['sym'] ?> <?= h($cat) ?></span>
                (<?= $counts[$cat] ?>)
            </a>
        <?php endforeach; ?>
    </div>

    <?php if ($error): ?>
        <div class="error"><?= h($error) ?></div>
    <?php else: ?>
    <div class="wrap">
        <table>
            <thead>
            <tr>
                <th>#</th>
                <th>Username</th>
                <th>Date &amp; time</th>
                <th>User-agent / device</th>
                <th>Location</th>
                <th>GPS (lat, lng)</th>
                <th>Category</th>
                <th>Description</th>
            </tr>
            </thead>
            <tbody>
            <?php foreach ($rows as $r): $b = $badge[$r['category']] ?? ['sym' => '', 'cls' => '']; ?>
                <tr>
                    <td><?= (int) $r['id'] ?></td>
                    <td><?= h($r['username']) ?></td>
                    <td><?= h($r['created_at']) ?></td>
                    <td class="ua">
                        <?= h($r['device_info']) ?><br>
                        <?= h($r['user_agent']) ?>
                    </td>
                    <td><?= h($r['location_name'] !== '' ? $r['location_name'] : '-') ?></td>
                    <td>
                        <a href="https://www.google.com/maps?q=<?= h($r['latitude']) ?>,<?= h($r['longitude']) ?>" target="_blank" rel="noopener">
                            <?= h(number_format((float) $r['latitude'], 6)) ?>, <?= h(number_format((float) $r['longitude'], 6)) ?>
                        </a>
                    </td>
                    <td><span class="badge <?= $b['cls'] ?>"><?= $b['sym'] ?> <?= h($r['category']) ?></span></td>
                    <td class="desc"><?= h($r['description']) ?></td>
                </tr>
            <?php endforeach; ?>
            <?php if (!$rows): ?>
                <tr><td colspan="8" class="empty">No reports yet. Send one from the app!</td></tr>
            <?php endif; ?>
            </tbody>
        </table>
    </div>
    <?php endif; ?>
</main>
<footer>
    JSON API used by the app: <code>api/get_reports.php</code> (GET) and <code>api/add_report.php</code> (POST).
    Times are Asia/Kuala_Lumpur.
</footer>
</body>
</html>
