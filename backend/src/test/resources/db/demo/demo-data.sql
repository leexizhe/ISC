-- Demo data for manual testing and the Playwright e2e run. Liquibase never runs it: the backend creates the schema and
-- courses on startup, then the demo-data service in docker-compose.yml loads this into an empty database (README, "Reset
-- the demo data"). It first empties every data table, so it can also be run again by hand at any time. All dates
-- are relative to the day it runs, so it always gives released past sessions, an exam today, upcoming sessions and a
-- pending queue. Timestamps are UTC (UTC_TIMESTAMP()); exam and expiry dates are Singapore business dates (CURDATE(),
-- MySQL runs with TZ=Asia/Singapore). NRIC/FIN numbers are made up but pass the checksum. All emails go to example.com
-- (caught by Mailpit). The e2e specs rely on these rows: see frontend/e2e/demo-data.ts before changing them.

-- Start empty. Courses (reference data from the main changelog) and app_user stay. TRUNCATE also resets the ids, which
-- the e2e specs rely on.
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE email_log;
TRUNCATE TABLE certificate;
TRUNCATE TABLE registration;
TRUNCATE TABLE exam_session;
TRUNCATE TABLE participant_photo;
TRUNCATE TABLE participant;
SET FOREIGN_KEY_CHECKS = 1;

-- Participants: 7 locals (NRIC) and 9 foreigners (passport, some with FIN). The 7 named "<AREA> TEST - ..." are the
-- ones the e2e specs use; the name says what to try with them. The rest have realistic names for demos.
INSERT INTO participant (id, residency, id_key, full_name, date_of_birth, email, mobile, company, coc_grade, coc_number,
                         nric, citizenship, passport_no, nationality, passport_expiry, fin, created_at, updated_at)
VALUES
  (1, 'LOCAL', 'NRIC:S7834521G', 'LOOKUP TEST - RETURNING PARTICIPANT', '1978-04-12', 'lookup.test@example.com', '+65 9123 4501',
   'Harbour Link Ferries Pte Ltd', 'Class 3 Deck (Officer of the Watch)', 'SG-COC-3-104521',
   'S7834521G', 'SINGAPORE_CITIZEN', NULL, 'SINGAPORE', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 40 DAY, UTC_TIMESTAMP() - INTERVAL 40 DAY),
  (2, 'LOCAL', 'NRIC:S8123456F', 'PHOTO TEST - NO PHOTO YET', '1981-09-03', 'photo.test@example.com', '+65 9123 4502',
   'Lion Gate Towage Pte Ltd', 'Harbour Craft Master (Port Limit)', 'SG-HCM-208811',
   'S8123456F', 'SINGAPORE_CITIZEN', NULL, 'SINGAPORE', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 20 DAY, UTC_TIMESTAMP() - INTERVAL 20 DAY),
  (3, 'LOCAL', 'NRIC:T0245678D', 'LIM JUN HAO', '2002-01-27', 'junhao.lim@example.com', '+65 9123 4503',
   'Straits Tanker Services Pte Ltd', 'Class 4 Deck', 'SG-COC-4-311902',
   'T0245678D', 'SINGAPORE_CITIZEN', NULL, 'SINGAPORE', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 25 DAY, UTC_TIMESTAMP() - INTERVAL 25 DAY),
  (4, 'LOCAL', 'NRIC:S6912345G', 'RAJESH S/O KUMAR', '1969-06-18', 'rajesh.kumar@example.com', '+65 9123 4504',
   'Meridian Shipmanagement Pte Ltd', 'Class 1 Deck (Master)', 'SG-COC-1-099812',
   'S6912345G', 'PERMANENT_RESIDENT', NULL, 'SINGAPORE', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 10 DAY, UTC_TIMESTAMP() - INTERVAL 10 DAY),
  (5, 'LOCAL', 'NRIC:S8567012C', 'GOH SIEW LING', '1985-11-30', 'siewling.goh@example.com', '+65 9123 4505',
   'Harbour Link Ferries Pte Ltd', 'Port Limit Special Grade', 'SG-PLSG-40213',
   'S8567012C', 'SINGAPORE_CITIZEN', NULL, 'SINGAPORE', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 40 DAY, UTC_TIMESTAMP() - INTERVAL 40 DAY),
  (6, 'LOCAL', 'NRIC:T0156789B', 'DUPLICATE TEST - ALREADY PENDING FOR BSC', '2001-03-09', 'duplicate.test@example.com', '+65 9123 4506',
   'Pasir Panjang Bunker Survey Pte Ltd', 'Class 5 Deck', NULL,
   'T0156789B', 'SINGAPORE_CITIZEN', NULL, 'SINGAPORE', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 3 DAY, UTC_TIMESTAMP() - INTERVAL 3 DAY),
  (7, 'LOCAL', 'NRIC:S7701234F', 'ONG KAH SENG', '1977-07-21', 'kahseng.ong@example.com', '+65 9123 4507',
   'Lion Gate Towage Pte Ltd', 'Class 2 Deck (Chief Mate)', 'SG-COC-2-150077',
   'S7701234F', 'PERMANENT_RESIDENT', NULL, 'SINGAPORE', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 18 DAY, UTC_TIMESTAMP() - INTERVAL 18 DAY),
  (8, 'FOREIGNER', 'PASSPORT:VIETNAM:C1234567', 'SESSION TEST - WILL FAIL PFSC', '1990-05-14', 'session.fail@example.com', '+65 8123 4508',
   'Straits Tanker Services Pte Ltd', 'Class 3 Deck (Officer of the Watch)', 'VN-COC-77120',
   NULL, NULL, 'C1234567', 'VIETNAM', CURDATE() + INTERVAL 30 MONTH, 'G5123456T', UTC_TIMESTAMP() - INTERVAL 40 DAY,
   UTC_TIMESTAMP() - INTERVAL 40 DAY),
  (9, 'FOREIGNER', 'PASSPORT:MALAYSIA:A31234567', 'AHMAD FAUZI BIN YUSOF', '1983-12-02', 'fauzi.yusof@example.com',
   '+60 12 345 6709', 'Johor Strait Ferries Sdn Bhd', 'Harbour Craft Master (Port Limit)', 'MY-HCM-55021',
   NULL, NULL, 'A31234567', 'MALAYSIA', CURDATE() + INTERVAL 40 MONTH, 'F2345678T', UTC_TIMESTAMP() - INTERVAL 40 DAY,
   UTC_TIMESTAMP() - INTERVAL 40 DAY),
  (10, 'FOREIGNER', 'PASSPORT:INDONESIA:X1234567', 'SESSION TEST - WILL PASS PFSC', '1987-08-25', 'session.pass@example.com',
   '+62 812 3456 7810', 'Batam Marine Express PT', 'Class 2 Deck (Chief Mate)', 'ID-COC-2-88231',
   NULL, NULL, 'X1234567', 'INDONESIA', CURDATE() + INTERVAL 20 MONTH, NULL, UTC_TIMESTAMP() - INTERVAL 2 DAY,
   UTC_TIMESTAMP() - INTERVAL 2 DAY),
  (11, 'FOREIGNER', 'PASSPORT:INDIA:Z4567890', 'REREGISTER TEST - ABSENT FOR PLTM', '1975-02-11', 'reregister.test@example.com', '+65 8123 4511',
   'Meridian Shipmanagement Pte Ltd', 'Class 1 Deck (Master)', 'IN-COC-1-40912',
   NULL, NULL, 'Z4567890', 'INDIA', CURDATE() + INTERVAL 60 MONTH, 'G6789012X', UTC_TIMESTAMP() - INTERVAL 25 DAY,
   UTC_TIMESTAMP() - INTERVAL 25 DAY),
  (12, 'FOREIGNER', 'PASSPORT:MYANMAR:MA123456', 'EMAIL TEST - BOUNCED NOTICE', '1993-10-08', 'bounced.email@example.com', '+65 8123 4512',
   'Lion Gate Towage Pte Ltd', 'Class 4 Deck', 'MM-COC-4-30019',
   NULL, NULL, 'MA123456', 'MYANMAR', CURDATE() + INTERVAL 14 MONTH, NULL, UTC_TIMESTAMP() - INTERVAL 18 DAY,
   UTC_TIMESTAMP() - INTERVAL 18 DAY),
  (13, 'FOREIGNER', 'PASSPORT:PHILIPPINES:P1234567A', 'JOSE MIGUEL SANTOS', '1986-04-19', 'jose.santos@example.com',
   '+65 8123 4513', 'Straits Tanker Services Pte Ltd', 'Foreign CoC (endorsed by MPA)', 'PH-COC-2-61877',
   NULL, NULL, 'P1234567A', 'PHILIPPINES', CURDATE() + INTERVAL 50 MONTH, NULL, UTC_TIMESTAMP() - INTERVAL 25 DAY,
   UTC_TIMESTAMP() - INTERVAL 25 DAY),
  (14, 'FOREIGNER', 'PASSPORT:CHINA:E12345678', 'ZHANG WEI', '1979-09-09', 'zhang.wei@example.com', '+65 8123 4514',
   'Pacific Star Shipping Pte Ltd', 'Class 1 Deck (Master)', 'CN-COC-1-20391',
   NULL, NULL, 'E12345678', 'CHINA', CURDATE() + INTERVAL 70 MONTH, NULL, UTC_TIMESTAMP() - INTERVAL 10 DAY,
   UTC_TIMESTAMP() - INTERVAL 10 DAY),
  (15, 'FOREIGNER', 'PASSPORT:BANGLADESH:BX0123456', 'MD RAHIM UDDIN', '1995-01-15', 'rahim.uddin@example.com',
   '+65 8123 4515', 'Pasir Panjang Bunker Survey Pte Ltd', 'Class 5 Deck', NULL,
   NULL, NULL, 'BX0123456', 'BANGLADESH', CURDATE() + INTERVAL 36 MONTH, NULL, UTC_TIMESTAMP() - INTERVAL 5 DAY,
   UTC_TIMESTAMP() - INTERVAL 5 DAY),
  (16, 'FOREIGNER', 'PASSPORT:NORWAY:31234567', 'ERIK JOHANSEN', '1972-06-06', 'erik.johansen@example.com',
   '+47 912 34 516', 'Nordic Offshore Pte Ltd', 'Class 1 Deck (Master)', 'NO-COC-1-11872',
   NULL, NULL, '31234567', 'NORWAY', CURDATE() + INTERVAL 80 MONTH, NULL, UTC_TIMESTAMP() - INTERVAL 8 DAY,
   UTC_TIMESTAMP() - INTERVAL 8 DAY);

-- Exam sessions: two with results released, one today (ready for results entry), one notified, one still planned.
INSERT INTO exam_session (id, course_id, exam_date, start_time, venue, coordinator_name, coordinator_email, capacity,
                          status, notified_at, results_released_at, created_at)
VALUES
  (1, (SELECT id FROM course WHERE code = 'PFSC'), CURDATE() - INTERVAL 28 DAY, '09:00:00',
   'ISC Full Mission Shiphandling Simulator - Bridge 1', 'Capt Lim Wei Ming', 'weiming.lim@isc.example.com', 8,
   'RESULTS_RELEASED', UTC_TIMESTAMP() - INTERVAL 35 DAY, UTC_TIMESTAMP() - INTERVAL 27 DAY, UTC_TIMESTAMP() - INTERVAL 36 DAY),
  (2, (SELECT id FROM course WHERE code = 'PLTM'), CURDATE() - INTERVAL 12 DAY, '08:30:00',
   'ISC Full Mission Shiphandling Simulator - Bridge 2', 'Capt Sarah Chua', 'sarah.chua@isc.example.com', 8,
   'RESULTS_RELEASED', UTC_TIMESTAMP() - INTERVAL 19 DAY, UTC_TIMESTAMP() - INTERVAL 11 DAY, UTC_TIMESTAMP() - INTERVAL 20 DAY),
  (3, (SELECT id FROM course WHERE code = 'PESV-REF'), CURDATE(), '09:00:00',
   'ISC Part-Task Simulator Room', 'Capt Lim Wei Ming', 'weiming.lim@isc.example.com', 6,
   'NOTIFIED', UTC_TIMESTAMP() - INTERVAL 6 DAY, NULL, UTC_TIMESTAMP() - INTERVAL 7 DAY),
  (4, (SELECT id FROM course WHERE code = 'TMT-NEW'), CURDATE() + INTERVAL 6 DAY, '09:00:00',
   'ISC Tug Simulator', 'Capt Harun Osman', 'harun.osman@isc.example.com', 6,
   'NOTIFIED', UTC_TIMESTAMP() - INTERVAL 1 DAY, NULL, UTC_TIMESTAMP() - INTERVAL 2 DAY),
  (5, (SELECT id FROM course WHERE code = 'PELV'), CURDATE() + INTERVAL 15 DAY, '08:30:00',
   'ISC Full Mission Shiphandling Simulator - Bridge 1', 'Capt Sarah Chua', 'sarah.chua@isc.example.com', 4,
   'PLANNED', NULL, NULL, UTC_TIMESTAMP() - INTERVAL 1 DAY);

-- Registrations across every stage of the lifecycle.
INSERT INTO registration (id, participant_id, course_id, exam_session_id, status, attempt_no, remarks, result,
                          assessor_remarks, registered_at, result_recorded_at)
VALUES
  -- Session 1 (PFSC, released): 3 passed, 1 failed.
  (1, 1, (SELECT id FROM course WHERE code = 'PFSC'), 1, 'PASSED', 1, NULL, 'PASS', NULL,
   UTC_TIMESTAMP() - INTERVAL 40 DAY, UTC_TIMESTAMP() - INTERVAL 27 DAY),
  (2, 5, (SELECT id FROM course WHERE code = 'PFSC'), 1, 'PASSED', 1, 'Company-sponsored', 'PASS',
   'Strong crowd-control briefing', UTC_TIMESTAMP() - INTERVAL 40 DAY, UTC_TIMESTAMP() - INTERVAL 27 DAY),
  (3, 9, (SELECT id FROM course WHERE code = 'PFSC'), 1, 'PASSED', 1, NULL, 'PASS', NULL,
   UTC_TIMESTAMP() - INTERVAL 39 DAY, UTC_TIMESTAMP() - INTERVAL 27 DAY),
  (4, 8, (SELECT id FROM course WHERE code = 'PFSC'), 1, 'FAILED', 1, NULL, 'FAIL',
   'Did not complete the abandon-ship drill within the time limit', UTC_TIMESTAMP() - INTERVAL 38 DAY, UTC_TIMESTAMP() - INTERVAL 27 DAY),
  -- Session 2 (PLTM, released): 2 passed, 1 absent (not yet re-registered).
  (5, 3, (SELECT id FROM course WHERE code = 'PLTM'), 2, 'PASSED', 1, NULL, 'PASS', NULL,
   UTC_TIMESTAMP() - INTERVAL 25 DAY, UTC_TIMESTAMP() - INTERVAL 11 DAY),
  (6, 13, (SELECT id FROM course WHERE code = 'PLTM'), 2, 'PASSED', 1, NULL, 'PASS', 'Good cargo-emergency handling',
   UTC_TIMESTAMP() - INTERVAL 25 DAY, UTC_TIMESTAMP() - INTERVAL 11 DAY),
  (7, 11, (SELECT id FROM course WHERE code = 'PLTM'), 2, 'ABSENT', 1, NULL, 'ABSENT', 'Did not attend',
   UTC_TIMESTAMP() - INTERVAL 24 DAY, UTC_TIMESTAMP() - INTERVAL 11 DAY),
  -- Session 3 (PESV-REF, today): awaiting results.
  (8, 4, (SELECT id FROM course WHERE code = 'PESV-REF'), 3, 'SCHEDULED', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 10 DAY, NULL),
  (9, 14, (SELECT id FROM course WHERE code = 'PESV-REF'), 3, 'SCHEDULED', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 10 DAY, NULL),
  -- Session 4 (TMT-NEW, next week, notified).
  (10, 2, (SELECT id FROM course WHERE code = 'TMT-NEW'), 4, 'SCHEDULED', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 20 DAY, NULL),
  (11, 12, (SELECT id FROM course WHERE code = 'TMT-NEW'), 4, 'SCHEDULED', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 18 DAY, NULL),
  (12, 7, (SELECT id FROM course WHERE code = 'TMT-NEW'), 4, 'SCHEDULED', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 18 DAY, NULL),
  -- Session 5 (PELV, planned, not yet notified).
  (13, 16, (SELECT id FROM course WHERE code = 'PELV'), 5, 'SCHEDULED', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 8 DAY, NULL),
  (14, 11, (SELECT id FROM course WHERE code = 'PELV'), 5, 'SCHEDULED', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 6 DAY, NULL),
  -- Pending queue, ready to be grouped.
  (15, 8, (SELECT id FROM course WHERE code = 'PFSC'), NULL, 'PENDING', 2, 'Re-registration after failed attempt',
   NULL, NULL, UTC_TIMESTAMP() - INTERVAL 20 DAY, NULL),
  (16, 10, (SELECT id FROM course WHERE code = 'PFSC'), NULL, 'PENDING', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 2 DAY, NULL),
  (17, 6, (SELECT id FROM course WHERE code = 'BSC'), NULL, 'PENDING', 1, 'Company-sponsored', NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 3 DAY, NULL),
  (18, 15, (SELECT id FROM course WHERE code = 'BSC'), NULL, 'PENDING', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 1 DAY, NULL),
  (19, 3, (SELECT id FROM course WHERE code = 'PLSG'), NULL, 'PENDING', 1, NULL, NULL, NULL,
   UTC_TIMESTAMP() - INTERVAL 4 DAY, NULL),
  (20, 7, (SELECT id FROM course WHERE code = 'PELV-REN'), NULL, 'PENDING', 1, 'Exemption expires next month', NULL,
   NULL, UTC_TIMESTAMP() - INTERVAL 1 DAY, NULL),
  -- Cancelled at the counter.
  (21, 15, (SELECT id FROM course WHERE code = 'PFSC'), NULL, 'CANCELLED', 1, 'Switched to the Bunker Surveying Course',
   NULL, NULL, UTC_TIMESTAMP() - INTERVAL 5 DAY, NULL);

-- Certificates for every pass, numbered the way CertificateService does (ISC-<course>-<year>-<seq>).
INSERT INTO certificate (registration_id, cert_no, issue_date, expiry_date, created_at)
SELECT r.id,
       CONCAT('ISC-', c.code, '-', YEAR(DATE(s.results_released_at)), '-',
              LPAD(ROW_NUMBER() OVER (PARTITION BY c.code ORDER BY r.id), 5, '0')),
       DATE(s.results_released_at),
       IF(c.cert_validity_years > 0, DATE(s.results_released_at) + INTERVAL c.cert_validity_years YEAR, NULL),
       s.results_released_at
FROM registration r
JOIN exam_session s ON s.id = r.exam_session_id
JOIN course c ON c.id = r.course_id
WHERE r.status = 'PASSED';

-- Email log, mirroring what MailService would have sent for the sessions above.
INSERT INTO email_log (type, recipient, subject, status, exam_session_id, registration_id, attempts, created_at, sent_at)
SELECT 'SESSION_PARTICIPANT', p.email,
       CONCAT('[ISC] Exam Notification: ', c.name, ' on ', DATE_FORMAT(s.exam_date, '%W, %e %M %Y')),
       'SENT', s.id, r.id, 1, s.notified_at, s.notified_at
FROM registration r
JOIN participant p ON p.id = r.participant_id
JOIN exam_session s ON s.id = r.exam_session_id
JOIN course c ON c.id = s.course_id
WHERE s.notified_at IS NOT NULL
ORDER BY s.id, r.id;

INSERT INTO email_log (type, recipient, subject, status, exam_session_id, registration_id, attempts, created_at, sent_at)
SELECT 'SESSION_COORDINATOR', s.coordinator_email,
       CONCAT('[ISC] Candidate Roster: ', c.code, ' on ', DATE_FORMAT(s.exam_date, '%W, %e %M %Y'),
              ' (', COUNT(r.id), ' candidates)'),
       'SENT', s.id, NULL, 1, s.notified_at, s.notified_at
FROM exam_session s
JOIN course c ON c.id = s.course_id
JOIN registration r ON r.exam_session_id = s.id
WHERE s.notified_at IS NOT NULL
GROUP BY s.id, c.code, s.exam_date, s.coordinator_email, s.notified_at
ORDER BY s.id;

INSERT INTO email_log (type, recipient, subject, status, exam_session_id, registration_id, attempts, created_at, sent_at)
SELECT IF(r.status = 'PASSED', 'ECERT', 'FAIL_REREGISTER'), p.email,
       IF(r.status = 'PASSED',
          CONCAT('[ISC] Congratulations - E-Certificate for ', c.name),
          CONCAT('[ISC] Assessment Result: ', c.name, ' - Please Register for the Next Exam')),
       'SENT', s.id, r.id, 1, s.results_released_at, s.results_released_at
FROM registration r
JOIN participant p ON p.id = r.participant_id
JOIN exam_session s ON s.id = r.exam_session_id
JOIN course c ON c.id = s.course_id
WHERE s.status = 'RESULTS_RELEASED'
ORDER BY s.id, r.id;

-- One bounced notice, so the dashboard and email log show a failure to resend.
UPDATE email_log
SET status = 'FAILED', sent_at = NULL, attempts = 2,
    error_message = '550 5.1.1 <bounced.email@example.com>: Recipient address rejected: Mailbox full'
WHERE type = 'SESSION_PARTICIPANT' AND registration_id = 11;
