-- Adds the admin history pages to Menu Management:
--   /admin/cawisehistory             (CA wise History)
--   /admin/viewhistory/audithistory  (Audit History)
-- and the detail page opened from each list.
-- Safe to run more than once. Rows are added only when missing, under the active
-- ADMIN menu that already holds CA wise History, or else the one named View History.

INSERT INTO admin_user_management.sub_menu_master (
    menu_id,
    submenu_name,
    submenu_path,
    sub_menu_order,
    tracker_heading,
    created_by,
    updated_by,
    status,
    created,
    updated
)
SELECT
    target.menu_id,
    seed.submenu_name,
    seed.submenu_path,
    COALESCE((
        SELECT MAX(s.sub_menu_order)
        FROM admin_user_management.sub_menu_master s
        WHERE s.menu_id = target.menu_id
    ), 0) + seed.order_offset,
    seed.submenu_name,
    'system',
    'system',
    'Active',
    NOW(),
    NOW()
FROM (
    SELECT m.menu_id
    FROM admin_user_management.menu_master m
    JOIN admin_user_management.role_master r ON r.role_id = m.role_id
    LEFT JOIN admin_user_management.sub_menu_master ca
        ON ca.menu_id = m.menu_id AND ca.submenu_path = 'cawisehistory'
    WHERE m.status = 'Active'
      AND r.status = 'Active'
      AND LOWER(TRIM(COALESCE(r.path, ''))) = 'admin'
      AND (ca.sub_menu_id IS NOT NULL OR LOWER(TRIM(m.menu_name)) = 'view history')
    ORDER BY (ca.sub_menu_id IS NOT NULL) DESC, m.menu_id
    LIMIT 1
) AS target
JOIN (
    VALUES
        ('CA wise History', 'cawisehistory', 1),
        ('Audit History', 'viewhistory/audithistory', 2)
) AS seed(submenu_name, submenu_path, order_offset) ON TRUE
WHERE NOT EXISTS (
        SELECT 1
        FROM admin_user_management.sub_menu_master already
        JOIN admin_user_management.menu_master am ON am.menu_id = already.menu_id
        JOIN admin_user_management.role_master ar ON ar.role_id = am.role_id
        WHERE LOWER(TRIM(COALESCE(ar.path, ''))) = 'admin'
          AND already.submenu_path = seed.submenu_path
  );

-- Detail pages, for every role that has the list page.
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
JOIN (
    VALUES
        ('cawisehistory', 'Licensee History', 'licenseehistory'),
        ('viewhistory/audithistory', 'Auditor History', 'auditorhistory')
) AS seed(submenu_path, internal_name, internal_path)
    ON sm.submenu_path = seed.submenu_path
WHERE sm.status = 'Active'
  AND NOT EXISTS (
        SELECT 1
        FROM admin_user_management.sub_menu_internal_master already
        WHERE already.sub_menu_id = sm.sub_menu_id
          AND already.submenu_internal_path = seed.internal_path
  );
