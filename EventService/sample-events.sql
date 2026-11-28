-- Optional sample catalog. Run manually against the intended EventService database.
-- Existing events and inventory are preserved; rerunning skips matching samples.
BEGIN;

SELECT pg_advisory_xact_lock(20261129, 8082);

INSERT INTO event_table (
    event, location, category, subcategory, event_date, event_time,
    description, price, total_seats, available_seats, held_seats, booked_seats,
    booking_available_from, created_at, updated_at
)
SELECT sample.event, sample.location, sample.category, sample.subcategory,
    sample.event_date, sample.event_time, sample.description, sample.price,
    100, 100, 0, 0, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES
    ('Samyak 2026', 'KL University, Vijayawada', 'Cultural', 'College Festival',
        DATE '2026-12-15', TIME '10:00:00',
        'Sample campus festival featuring student performances, activities, and exhibitions.', 250.0),
    ('KLU Tech Summit', 'KL University, Vijayawada', 'Technology', 'Conference',
        DATE '2026-12-18', TIME '09:30:00',
        'Sample technology conference with talks, project demonstrations, and developer sessions.', 350.0),
    ('Campus Music Night', 'Open Air Auditorium, Vijayawada', 'Music', 'Live Concert',
        DATE '2026-12-20', TIME '18:30:00',
        'Sample live music evening featuring campus bands and acoustic performances.', 500.0),
    ('Startup Connect', 'Innovation Centre, Hyderabad', 'Business', 'Networking',
        DATE '2027-01-08', TIME '11:00:00',
        'Sample networking event for student founders, mentors, and aspiring entrepreneurs.', 200.0),
    ('Creative Arts Showcase', 'Campus Arts Hall, Guntur', 'Arts', 'Exhibition',
        DATE '2027-01-10', TIME '15:00:00',
        'Sample showcase of student photography, painting, crafts, and design projects.', 150.0),
    ('Campus Sports Fest', 'University Sports Ground, Vijayawada', 'Sports', 'College Sports',
        DATE '2027-01-16', TIME '08:00:00',
        'Sample campus sports festival featuring team events and athletics.', 100.0)
) AS sample(event, location, category, subcategory, event_date, event_time, description, price)
WHERE NOT EXISTS (
    SELECT 1 FROM event_table existing
    WHERE existing.event = sample.event
      AND existing.event_date = sample.event_date
      AND existing.location = sample.location
);

COMMIT;
