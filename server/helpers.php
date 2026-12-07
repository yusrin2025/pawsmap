<?php
/**
 * Shared helpers: categories, input sanitising, JSON output, HTML escaping.
 */
date_default_timezone_set('Asia/Kuala_Lumpur');

const PAWS_CATEGORIES = ['Needs Help', 'Feeding Spot', 'Up for Adoption'];

/** Send a JSON response and stop. */
function json_response(int $status, array $body): void
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store');
    echo json_encode($body, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

/**
 * Basic input sanitisation: reject invalid UTF-8, strip HTML tags and control
 * characters, collapse spaces, trim and cut to $max characters.
 */
function clean_text($value, int $max): string
{
    if (!is_string($value) || !mb_check_encoding($value, 'UTF-8')) {
        return '';
    }
    $value = strip_tags($value);
    $value = preg_replace('/[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/u', '', $value) ?? '';
    $value = preg_replace('/[ \t]+/u', ' ', $value) ?? '';
    $value = trim($value);
    return mb_substr($value, 0, $max);
}

/** HTML-escape for output. */
function h($value): string
{
    return htmlspecialchars((string) $value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
