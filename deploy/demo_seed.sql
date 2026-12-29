-- DEMO ONLY. Fresh schema after V1. Password: CampusDemo!29
SET NAMES utf8mb4;
SET time_zone='+08:00';
START TRANSACTION;
SET @pwd='$2a$12$NLhDMEs15w0G2KpqMGCPXucnbMyWlUbfuYL7KKt38y79KQFml.yqi';
SET @d=CURDATE()+INTERVAL 1 DAY;
INSERT INTO sys_user(id,username,password_hash,role_code) VALUES
(1,'admin_all',@pwd,'ADMIN'),(2,'admin_study',@pwd,'ADMIN');
INSERT INTO sys_user(id,username,password_hash,role_code)
WITH RECURSIVE n AS (SELECT 1 i UNION ALL SELECT i+1 FROM n WHERE i<20)
SELECT 100+i,CONCAT('student',LPAD(i,2,'0')),@pwd,'STUDENT' FROM n;
INSERT INTO student_profile SELECT CONCAT('DEMO',id),CONCAT('模拟学生',id),'软件学院','软件一班',id FROM sys_user WHERE role_code='STUDENT';
INSERT INTO student_profile VALUES('DEMO121','待激活学生','软件学院','软件二班',NULL);
INSERT INTO booking_guard SELECT user_id FROM student_profile WHERE user_id IS NOT NULL;
INSERT INTO venue(id,name,category,capacity,location) VALUES
(1,'第一自习室','STUDY',2,'教学楼 201'),(2,'羽毛球馆','BADMINTON',4,'体育中心'),
(3,'校图书馆','LIBRARY',1,'图书馆三楼'),(4,'考研室','EXAM',1,'教学楼 301');
INSERT INTO admin_venue VALUES(1,1),(1,2),(1,3),(1,4),(2,1);
INSERT INTO admin_grant VALUES(1,'STUDENT_MANAGE'),(1,'PASSWORD_RESET'),(1,'POLICY_EDIT');
INSERT INTO venue_resource(id,venue_id,code,kind,near_window,has_socket,row_no,col_no) VALUES
(1,1,'A01','SEAT',1,1,1,1),(2,1,'A02','SEAT',0,1,1,2),
(3,2,'1号场','COURT',0,0,NULL,NULL),(4,3,'L01','SEAT',1,0,1,1),(5,4,'E01','SEAT',0,1,1,1);
INSERT INTO opening_rule(venue_id,iso_day,open_hour,close_hour)
WITH RECURSIVE n AS (SELECT 1 i UNION ALL SELECT i+1 FROM n WHERE i<7)
SELECT v.id,n.i,8,21 FROM venue v CROSS JOIN n;
INSERT INTO resource_slot(resource_id,venue_id,starts_at)
WITH RECURSIVE n AS (SELECT 0 i UNION ALL SELECT i+1 FROM n WHERE i<90)
SELECT r.id,r.venue_id,TIMESTAMP(DATE_ADD(CURDATE(),INTERVAL (i DIV 13) DAY),MAKETIME(8+MOD(i,13),0,0))
FROM venue_resource r CROSS JOIN n;
INSERT INTO announcement(venue_id,author_id,title,body,starts_at,ends_at)
VALUES(1,1,'开放通知','每日开放 08:00 至 21:00，请提前预约。',CURDATE(),CURDATE()+INTERVAL 7 DAY);
UPDATE resource_slot SET locked_by=1,locked_at=NOW(),lock_reason='插座检修' WHERE resource_id=5 AND starts_at=TIMESTAMP(@d,'16:00:00');
INSERT INTO reservation(id,student_id,slot_id,venue_id,starts_at,venue_name,resource_code,purpose,policy_version,cancel_deadline,
status,moderation,request_key,request_digest,version_no,reviewer_id,reviewed_at,reject_reason,cancelled_by,cancelled_at,cancel_reason)
SELECT HOUR(s.starts_at),101,s.id,1,s.starts_at,'第一自习室','A01','复习高数',1,s.starts_at-INTERVAL 30 MINUTE,
ELT(HOUR(s.starts_at)-7,'PENDING','APPROVED','REJECTED','CANCELLED'),'PASS',
CONCAT('seed-',s.id),UNHEX(SHA2(CONCAT('seed-',s.id),256)),IF(HOUR(s.starts_at)=8,0,1),
IF(HOUR(s.starts_at) IN (9,10),1,NULL),IF(HOUR(s.starts_at) IN (9,10),NOW(),NULL),
IF(HOUR(s.starts_at)=10,'用途需补充',NULL),IF(HOUR(s.starts_at)=11,101,NULL),
IF(HOUR(s.starts_at)=11,NOW(),NULL),IF(HOUR(s.starts_at)=11,'本人取消',NULL)
FROM resource_slot s WHERE s.resource_id=1 AND s.starts_at BETWEEN TIMESTAMP(@d,'08:00:00') AND TIMESTAMP(@d,'11:00:00');
INSERT INTO active_booking SELECT slot_id,id,student_id,starts_at FROM reservation WHERE status IN ('PENDING','APPROVED');
INSERT INTO notification(reservation_id,version_no,kind,body) VALUES (9,1,'APPROVED','已通过'),(10,1,'REJECTED','用途需补充');
COMMIT;
