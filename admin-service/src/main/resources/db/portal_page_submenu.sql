-- Adds pages that are opened from another page and were missing in Menu Management,
-- so opening them said "Unauthorized access":
--   /licensee/licenseedashboard/ldscissued, lesignissued, lasplist  (cards of the licensee dashboard)
--   /exlicensee/dashboard/ldscissued, lesignissued, lasplist       (the same cards for an ex-licensee)
--   /cca/uploadannualundertakings/annualauditrejection              (rejection of an annual audit)
--   /cca/uploadannualundertakings/annualauditfinalapproval         (CCA's final approval of an annual audit)
-- Safe to run more than once. Rows are added only when missing.

INSERT INTO admin_user_management.sub_menu_internal_master (
    sub_menu_id,
    submenu_internal_name,
    submenu_internal_path,
    tracker_heading,
    created_by,
    updated_by,
    status,
    created,
    updated
)
SELECT
    sm.sub_menu_id,
    seed.internal_name,
    seed.internal_path,
    seed.internal_name,
    'system',
    'system',
    'Active',
    NOW(),
    NOW()
FROM admin_user_management.sub_menu_master sm
JOIN admin_user_management.menu_master m ON m.menu_id = sm.menu_id
JOIN admin_user_management.role_master r ON r.role_id = m.role_id
JOIN (
    VALUES
        ('licensee', 'licenseedashboard', 'Digital Signature Certificate Issued', 'ldscissued'),
        ('licensee', 'licenseedashboard', 'eSign Issued', 'lesignissued'),
        ('licensee', 'licenseedashboard', 'Application Service Provider', 'lasplist'),
        ('exlicensee', 'dashboard', 'Digital Signature Certificate Issued', 'ldscissued'),
        ('exlicensee', 'dashboard', 'eSign Issued', 'lesignissued'),
        ('exlicensee', 'dashboard', 'Application Service Provider', 'lasplist'),
        ('cca', 'uploadannualundertakings', 'Annual Audit Rejection', 'annualauditrejection'),
        ('cca', 'uploadannualundertakings', 'Annual Audit Final Approval', 'annualauditfinalapproval')
) AS seed(role_path, submenu_path, internal_name, internal_path)
    ON LOWER(TRIM(COALESCE(r.path, ''))) = seed.role_path
   AND sm.submenu_path = seed.submenu_path
WHERE sm.status = 'Active'
  AND NOT EXISTS (
        SELECT 1
        FROM admin_user_management.sub_menu_internal_master already
        WHERE already.sub_menu_id = sm.sub_menu_id
          AND already.submenu_internal_path = seed.internal_path
  );
