# Entity Relationship Diagram (ERD)

## Entities

### lab_resources
- resource_id (PK)
- name
- type
- status
- location

### lab_users
- user_id (PK)
- name
- email
- role

### time_slot_bookings
- booking_id (PK)
- resource_id (FK)
- user_id (FK)
- start_time
- end_time
- status

### audit_logs
- log_id (PK)
- user_id (FK)
- action
- timestamp

## Relationships

1. One resource can have many bookings.
2. One user can make many bookings.
3. One user can have many audit log entries.

## Relationship Summary

lab_resources 1 ---- * time_slot_bookings

lab_users 1 ---- * time_slot_bookings

lab_users 1 ---- * audit_logs
