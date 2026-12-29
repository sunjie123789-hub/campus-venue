-- Read-only checks for a freshly seeded demo database
SET time_zone='+08:00';
SELECT (SELECT COUNT(*) FROM sys_user) users_total,(SELECT COUNT(*) FROM venue) venues,
(SELECT COUNT(*) FROM resource_slot) slots,(SELECT COUNT(*) FROM reservation) orders_total,
(SELECT COUNT(*) FROM active_booking) occupied,(SELECT COUNT(*) FROM notification) messages;
-- Expected zero inconsistencies for future slots
SELECT COUNT(*) AS inconsistent FROM reservation r LEFT JOIN active_booking a ON r.id=a.reservation_id
JOIN resource_slot s ON s.id=r.slot_id
WHERE r.starts_at>NOW() AND ((r.status IN ('PENDING','APPROVED'))<>(a.slot_id IS NOT NULL)
OR (a.slot_id IS NOT NULL AND (s.locked_by IS NOT NULL OR s.is_open=0)));
-- Tomorrow 14:00 window seats with socket
SELECT v.name,x.code,s.starts_at FROM resource_slot s JOIN venue_resource x ON s.resource_id=x.id
JOIN venue v ON v.id=s.venue_id LEFT JOIN active_booking a ON a.slot_id=s.id
WHERE s.starts_at=TIMESTAMP(CURDATE()+INTERVAL 1 DAY,'14:00:00') AND x.kind='SEAT'
AND x.near_window AND x.has_socket AND v.enabled AND x.enabled AND s.is_open AND s.locked_by IS NULL AND a.slot_id IS NULL;
