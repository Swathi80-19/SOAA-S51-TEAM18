# StageFront

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Customers discover events and hold, confirm, or cancel tickets. Organizers manage the shared event catalog. The user confirmed shared-catalog management on 28 November 2026; events are not owned by individual organizers.

## Product Purpose

Connect live event discovery and ticket inventory with a practical organizer workspace, using the existing independent Spring services through the gateway.

## Capabilities and Constraints

React/Vite frontend; UserService issues signed role-bearing JWTs. EventService owns event data and inventory. BookingService owns bookings. Organizer forms use existing create, update, delete, and attendee endpoints. Attendee data contains user IDs and booking status, not names or contact details. Payment collection is not implemented. User and organizer navigation derives from the verified sign-in profile, not a manual role switch.

EventService's scheduled booking opening feature uses an optional `bookingAvailableFrom` local date/time in Asia/Kolkata. Null means bookings are open. The inventory update rejects seat holds before the opening instant, and response `bookingOpen` tells the frontend whether customers can book. Organizer navigation is restricted to managing the catalog, as requested; customer browsing remains available to customers.

## Brand Commitments

Extend the existing StageFront customer interface; preserve its typography, palette, navigation, and customer booking flow.

## Evidence on Hand

README.md, Frontend/src, EventService/src/main/java/com/klef/sdp/controller/EventController.java, and the user's shared-catalog decision in this conversation.

## Product Principles

- Show real inventory and persisted event data.
- Keep services independent and route requests to the responsible service.
- Protect event management on the server as well as in navigation.
- Preserve entered event details when validation or saving fails.
