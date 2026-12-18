-- Dev seed data. Loaded ONLY with the `shared-dev` Spring profile (see README).
-- Repeatable + idempotent: safe to re-run, never overwrites or duplicates existing rows.
-- All seeded users share the test-only password: Password123!

-- 1. Users ('admin' is listed first so it gets id 1 on a fresh database)
INSERT INTO users (full_name, email, password_hash, role) VALUES
    ('admin',               'admin@unigig.test',       '$2a$10$FlSTsW/dj2LUEsmx3.fvF.IoS39kNncNcb54U3waObbGJCrWvUqlG', 'CLIENT'),
    ('Nour Client',         'client1@unigig.test',     '$2a$10$FlSTsW/dj2LUEsmx3.fvF.IoS39kNncNcb54U3waObbGJCrWvUqlG', 'CLIENT'),
    ('Omar Client',         'client2@unigig.test',     '$2a$10$FlSTsW/dj2LUEsmx3.fvF.IoS39kNncNcb54U3waObbGJCrWvUqlG', 'CLIENT'),
    ('Salma Freelancer',    'freelancer1@unigig.test', '$2a$10$FlSTsW/dj2LUEsmx3.fvF.IoS39kNncNcb54U3waObbGJCrWvUqlG', 'FREELANCER'),
    ('Youssef Freelancer',  'freelancer2@unigig.test', '$2a$10$FlSTsW/dj2LUEsmx3.fvF.IoS39kNncNcb54U3waObbGJCrWvUqlG', 'FREELANCER'),
    ('Hana EmptyWork',      'freelancer3@unigig.test', '$2a$10$FlSTsW/dj2LUEsmx3.fvF.IoS39kNncNcb54U3waObbGJCrWvUqlG', 'FREELANCER'),
    ('Karim DualRole',      'both1@unigig.test',       '$2a$10$FlSTsW/dj2LUEsmx3.fvF.IoS39kNncNcb54U3waObbGJCrWvUqlG', 'BOTH')
ON CONFLICT (email) DO NOTHING;

-- 2. Freelancer Profiles
INSERT INTO freelancer_profiles (user_id, title, bio, skills, portfolio_url)
SELECT u.id, v.title, v.bio, v.skills, v.portfolio_url
FROM (VALUES
    ('freelancer1@unigig.test', 'Full-stack student developer', 'CSE student who enjoys Angular and Spring Boot.',
        ARRAY['Angular', 'Spring Boot', 'PostgreSQL']::text[], 'https://example.com/salma'),
    ('freelancer2@unigig.test', 'Graphic & UI designer', 'Posters, logos and app mockups.',
        ARRAY['Figma', 'Illustrator']::text[], 'https://example.com/youssef'),
    ('freelancer3@unigig.test', 'Data science freshman', 'Python and pandas beginner looking for first gig.',
        ARRAY['Python', 'Pandas']::text[], 'https://example.com/hana'),
    ('both1@unigig.test', 'Mobile & Web builder', 'Posts club tasks and builds Flutter apps.',
        ARRAY['Flutter', 'TypeScript']::text[], 'https://example.com/karim')
) AS v(email, title, bio, skills, portfolio_url)
JOIN users u ON u.email = v.email
ON CONFLICT (user_id) DO NOTHING;

-- 3. Gigs (no budget/money columns):
--    - 15 OPEN gigs across all 8 categories (marketplace pagination: 10 on page 0, 5 on page 1;
--      includes owned OPEN gigs in top 5 for client1, client2, admin, and both1)
--    - 12 Ongoing gigs for freelancer1 (2 DELIVERED + 10 IN_PROGRESS -> My Work pagination: 10 + 2)
--    - 3 Finished gigs (COMPLETED) for freelancer1
--    - 2 Ongoing (1 IN_PROGRESS, 1 DELIVERED) + 1 Finished (COMPLETED) for freelancer2
--    - 0 assigned gigs for freelancer3 (empty state on both My Work tabs)
--    - 2 Ongoing (1 IN_PROGRESS, 1 DELIVERED) + 1 Finished (COMPLETED) for both1 (BOTH role)
--    - 1 CANCELED gig (excluded from Marketplace & My Work)
INSERT INTO gigs (title, description, status, client_id, assigned_freelancer_id, category_id, created_at, updated_at)
SELECT v.title, v.description, v.status, c.id, af.id, cat.id,
       NOW() - (v.age_hours * INTERVAL '1 hour'), NOW() - (v.age_hours * INTERVAL '1 hour')
FROM (VALUES
    -- 15 OPEN gigs (unassigned; top 5 include owned gigs for every client/both account)
    ('Landing page for a student club',    'One-page responsive site for the robotics club.',       'OPEN',        'client1@unigig.test', NULL,                      'Web Development',       1),
    ('Angular dashboard',                  'Admin dashboard with charts and tables.',               'OPEN',        'client1@unigig.test', NULL,                      'Web Development',       2),
    ('Fix Spring Boot REST bug',           'Endpoint returns 500 on empty payload.',                'OPEN',        'client2@unigig.test', NULL,                      'Web Development',       3),
    ('Campus club event website',          'Registration info and schedule page for tech summit.',  'OPEN',        'admin@unigig.test',   NULL,                      'Web Development',       4),
    ('Department room booking UI',         'Clean Angular UI for lab room availability.',           'OPEN',        'both1@unigig.test',   NULL,                      'Web Development',       5),
    ('Android study planner',              'Simple planner app with reminders.',                    'OPEN',        'client1@unigig.test', NULL,                      'Mobile Development',    6),
    ('Flutter campus map',                 'Map of faculty buildings with search.',                 'OPEN',        'client2@unigig.test', NULL,                      'Mobile Development',    7),
    ('Club logo redesign',                 'Modern logo and colour palette.',                       'OPEN',        'client1@unigig.test', NULL,                      'Graphic Design',        8),
    ('Event poster',                       'A3 poster for the annual career fair.',                 'OPEN',        'client2@unigig.test', NULL,                      'Graphic Design',        9),
    ('Translate thesis abstract',          'English to Arabic, about 300 words.',                   'OPEN',        'client1@unigig.test', NULL,                      'Writing & Translation', 10),
    ('Proofread lab report',               'Proofread a 10-page networks lab report.',              'OPEN',        'client2@unigig.test', NULL,                      'Writing & Translation', 11),
    ('Edit a promo video',                 'Cut a 60 second promo from raw footage.',               'OPEN',        'client1@unigig.test', NULL,                      'Video & Audio',         12),
    ('Clean survey dataset',               'Clean and summarise a CSV survey in Python.',           'OPEN',        'client2@unigig.test', NULL,                      'Data & Analytics',      13),
    ('Calculus tutoring',                  'Weekly sessions before the midterm.',                   'OPEN',        'client1@unigig.test', NULL,                      'Tutoring',              14),
    ('Misc: help moving lab equipment',    'Two hours of help on campus.',                          'OPEN',        'client2@unigig.test', NULL,                      'Other',                 15),

    -- Salma (freelancer1) Ongoing gigs: 2 DELIVERED + 10 IN_PROGRESS = 12 total (page=0 [10] & page=1 [2])
    ('Campus event registration API',      'Delivered backend awaiting client sign-off.',           'DELIVERED',   'client1@unigig.test', 'freelancer1@unigig.test', 'Web Development',       16),
    ('Lab attendance QR scanner',          'Delivered scanner awaiting TA review.',                 'DELIVERED',   'admin@unigig.test',   'freelancer1@unigig.test', 'Web Development',       17),
    ('Build a REST API (in progress)',     'Spring Boot API with JWT auth.',                        'IN_PROGRESS', 'client1@unigig.test', 'freelancer1@unigig.test', 'Web Development',       18),
    ('Database schema migration',          'Normalize club inventory tables in PostgreSQL.',        'IN_PROGRESS', 'client2@unigig.test', 'freelancer1@unigig.test', 'Web Development',       19),
    ('Course schedule parser',             'Parse PDF timetable into iCal format.',                 'IN_PROGRESS', 'client1@unigig.test', 'freelancer1@unigig.test', 'Data & Analytics',      20),
    ('Department noticeboard SPA',         'Angular standalone components for announcements.',      'IN_PROGRESS', 'client2@unigig.test', 'freelancer1@unigig.test', 'Web Development',       21),
    ('Algorithm visualizer widget',        'Interactive sorting animation for CS101.',              'IN_PROGRESS', 'client1@unigig.test', 'freelancer1@unigig.test', 'Web Development',       22),
    ('Student union poll backend',         'Rate-limited voting endpoints.',                        'IN_PROGRESS', 'client2@unigig.test', 'freelancer1@unigig.test', 'Web Development',       23),
    ('Library seat reservation UI',        'Responsive booking grid for reading rooms.',            'IN_PROGRESS', 'both1@unigig.test',   'freelancer1@unigig.test', 'Web Development',       24),
    ('Automated grading script',           'Python CLI runner for C lab submissions.',              'IN_PROGRESS', 'client1@unigig.test', 'freelancer1@unigig.test', 'Data & Analytics',      25),
    ('Club merch storefront',              'Simple catalog page with order export.',                'IN_PROGRESS', 'client2@unigig.test', 'freelancer1@unigig.test', 'Web Development',       26),
    ('Data structures tutoring',           'Two-week prep on trees and graphs.',                    'IN_PROGRESS', 'client1@unigig.test', 'freelancer1@unigig.test', 'Tutoring',              27),

    -- Salma (freelancer1) Finished gigs (3 COMPLETED)
    ('ACM chapter landing page',           'Deployed static site for regional contest.',            'COMPLETED',   'client1@unigig.test', 'freelancer1@unigig.test', 'Web Development',       28),
    ('SQL query optimization',             'Indexed slow reporting views.',                         'COMPLETED',   'client2@unigig.test', 'freelancer1@unigig.test', 'Data & Analytics',      29),
    ('Research bibliography formatter',    'Automated BibTeX cleanup for graduate seminar.',        'COMPLETED',   'admin@unigig.test',   'freelancer1@unigig.test', 'Writing & Translation', 30),

    -- Youssef (freelancer2) gigs: 2 Ongoing (1 IN_PROGRESS, 1 DELIVERED) + 1 Finished (COMPLETED)
    ('Mobile app prototype (in progress)', 'Figma clickable prototype for campus shuttle.',         'IN_PROGRESS', 'client2@unigig.test', 'freelancer2@unigig.test', 'Mobile Development',    31),
    ('Orientation week brochure layout',   'Delivered print PDF awaiting student union approval.',  'DELIVERED',   'client1@unigig.test', 'freelancer2@unigig.test', 'Graphic Design',        32),
    ('Finished poster (completed)',        'Delivered print-ready A3 poster.',                      'COMPLETED',   'client1@unigig.test', 'freelancer2@unigig.test', 'Graphic Design',        33),

    -- Karim (both1) gigs: 2 Ongoing (1 IN_PROGRESS, 1 DELIVERED) + 1 Finished (COMPLETED)
    ('Flutter club attendance app',        'Cross-platform check-in app for orientation.',          'IN_PROGRESS', 'client1@unigig.test', 'both1@unigig.test',       'Mobile Development',    34),
    ('Student handbook dark-mode theme',   'Delivered CSS tokens awaiting review.',                 'DELIVERED',   'client2@unigig.test', 'both1@unigig.test',       'Web Development',       35),
    ('Club kickoff slide template',        'Completed reusable presentation template.',             'COMPLETED',   'admin@unigig.test',   'both1@unigig.test',       'Graphic Design',        36),

    -- CANCELED gig
    ('Cancelled tutoring (canceled)',      'Canceled by client, should not be listed.',             'CANCELED',    'client2@unigig.test', NULL,                      'Tutoring',              37)
) AS v(title, description, status, client_email, assignee_email, category, age_hours)
JOIN users c ON c.email = v.client_email
LEFT JOIN users af ON af.email = v.assignee_email
JOIN categories cat ON cat.name = v.category
WHERE NOT EXISTS (
    SELECT 1 FROM gigs g WHERE g.title = v.title AND g.client_id = c.id
);

-- Backfill assigned_freelancer_id on any earlier Milestone 1 seeded gigs that predated V5
UPDATE gigs g
SET assigned_freelancer_id = af.id
FROM (VALUES
    ('Build a REST API (in progress)',     'client1@unigig.test', 'freelancer1@unigig.test'),
    ('Mobile app prototype (in progress)', 'client2@unigig.test', 'freelancer2@unigig.test'),
    ('Finished poster (completed)',        'client1@unigig.test', 'freelancer2@unigig.test')
) AS m(title, client_email, assignee_email)
JOIN users c ON c.email = m.client_email
JOIN users af ON af.email = m.assignee_email
WHERE g.title = m.title
  AND g.client_id = c.id
  AND g.assigned_freelancer_id IS NULL;

-- 4. Chat Threads (for testing GET /api/gigs/{gigId}/threads across client1, client2, admin, and both1)
INSERT INTO chat_threads (gig_id, freelancer_id, freelancer_name, status, created_at, updated_at)
SELECT g.id, f.id, f.full_name, v.thread_status,
       NOW() - (v.age_mins * INTERVAL '1 minute'),
       NOW() - (v.age_mins * INTERVAL '1 minute')
FROM (VALUES
    -- client1@unigig.test OPEN gig with 2 competing threads ('Angular dashboard' intentionally has 0 threads)
    ('Landing page for a student club', 'client1@unigig.test', 'freelancer1@unigig.test', 'OPEN',   15),
    ('Landing page for a student club', 'client1@unigig.test', 'freelancer2@unigig.test', 'OPEN',   5),

    -- admin@unigig.test OPEN gig with 2 competing threads
    ('Campus club event website',       'admin@unigig.test',   'freelancer1@unigig.test', 'OPEN',   20),
    ('Campus club event website',       'admin@unigig.test',   'freelancer2@unigig.test', 'OPEN',   10),

    -- client2@unigig.test OPEN gig with 1 thread
    ('Fix Spring Boot REST bug',        'client2@unigig.test', 'freelancer1@unigig.test', 'OPEN',   25),

    -- both1@unigig.test OPEN gig with 1 thread
    ('Department room booking UI',      'both1@unigig.test',   'freelancer2@unigig.test', 'OPEN',   30),

    -- Threads on an already-assigned IN_PROGRESS gig (winning freelancer OPEN, other freelancer CLOSED)
    ('Build a REST API (in progress)',  'client1@unigig.test', 'freelancer1@unigig.test', 'OPEN',   60),
    ('Build a REST API (in progress)',  'client1@unigig.test', 'both1@unigig.test',       'CLOSED', 90)
) AS v(gig_title, client_email, freelancer_email, thread_status, age_mins)
JOIN users c ON c.email = v.client_email
JOIN gigs g ON g.title = v.gig_title AND g.client_id = c.id
JOIN users f ON f.email = v.freelancer_email
ON CONFLICT (gig_id, freelancer_id) DO NOTHING;

-- 5. Chat Messages inside seeded threads
INSERT INTO chat_messages (thread_id, sender_id, body, created_at)
SELECT ct.id, s.id, v.body, NOW() - (v.age_mins * INTERVAL '1 minute')
FROM (VALUES
    ('Landing page for a student club', 'client1@unigig.test', 'freelancer1@unigig.test', 'freelancer1@unigig.test',
        'Hi Nour! I built our department club site in Angular—can have a responsive draft ready in 2 days.', 15),
    ('Landing page for a student club', 'client1@unigig.test', 'freelancer1@unigig.test', 'client1@unigig.test',
        'Sounds great Salma, do you have a link to any sample pages?', 12),
    ('Landing page for a student club', 'client1@unigig.test', 'freelancer2@unigig.test', 'freelancer2@unigig.test',
        'Hey! I can design the UI in Figma first and hand off clean HTML/CSS.', 5),
    ('Campus club event website',       'admin@unigig.test',   'freelancer1@unigig.test', 'freelancer1@unigig.test',
        'Happy to set up the summit schedule page with responsive Tailwind cards.', 20),
    ('Campus club event website',       'admin@unigig.test',   'freelancer2@unigig.test', 'freelancer2@unigig.test',
        'I can craft custom summit graphics and speaker banners for the site.', 10),
    ('Fix Spring Boot REST bug',        'client2@unigig.test', 'freelancer1@unigig.test', 'freelancer1@unigig.test',
        'I can inspect the controller validation and write a regression test.', 25),
    ('Department room booking UI',      'both1@unigig.test',   'freelancer2@unigig.test', 'freelancer2@unigig.test',
        'Would you like calendar grid wireframes before coding the Angular view?', 30),
    ('Build a REST API (in progress)',  'client1@unigig.test', 'freelancer1@unigig.test', 'freelancer1@unigig.test',
        'I have experience with Spring Security JWT filters and Flyway migrations.', 65),
    ('Build a REST API (in progress)',  'client1@unigig.test', 'freelancer1@unigig.test', 'client1@unigig.test',
        'Assigned the gig to you—let me know once the auth endpoints are pushed.', 60)
) AS v(gig_title, client_email, thread_freelancer_email, sender_email, body, age_mins)
JOIN users c ON c.email = v.client_email
JOIN gigs g ON g.title = v.gig_title AND g.client_id = c.id
JOIN users tf ON tf.email = v.thread_freelancer_email
JOIN chat_threads ct ON ct.gig_id = g.id AND ct.freelancer_id = tf.id
JOIN users s ON s.email = v.sender_email
WHERE NOT EXISTS (
    SELECT 1 FROM chat_messages cm WHERE cm.thread_id = ct.id AND cm.body = v.body
);
