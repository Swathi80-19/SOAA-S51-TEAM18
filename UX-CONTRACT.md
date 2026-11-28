# StageFront interaction contract

Visual source: [DESIGN.md](DESIGN.md). Business evidence: [PRODUCT.md](PRODUCT.md), existing EventController API, UserService registration roles, and the user's shared-catalog choice.

| Capability | Canonical owner | Source of truth | Allowed variants | Verification |
|---|---|---|---|---|
| Form | Frontend/src/components/FormField.jsx and EventFormPage.jsx | Existing event request API | create / edit | organizer integration tests |
| Select/Listbox | Native select when needed | Platform popup accepted | native | keyboard/browser |
| Date | Native date/time inputs in EventFormPage | EventRequest date and local-time fields | native | create/edit browser test |
| Scrollbar | Frontend/src/index.css | CSS root tokens | global baseline | computed style/browser |
| Toast | Persistent route-state success banner | Organizer list route | success | create/edit tests |
| CRUD | eventApi and organizer routes | EventController endpoints | return to list after save/delete | organizer integration tests |
| Dialog | ConfirmationDialog.jsx | Native dialog semantics | delete / discard draft | keyboard and focus tests |

The organizer workspace manages the shared catalog. EventService restricts create/update/delete to signed ORGANIZER or ADMIN roles; customer discovery and internal inventory contracts remain available. An event with held or booked seats cannot be deleted or reduced below committed capacity. Deletion is permanent and requires confirmation naming the event. This protects existing ticket records; no payment or refund workflow is added.

Search is local against the existing full-catalog endpoint and explicitly submitted or cleared, persisted with page in the URL. Lists show at most ten records per page. Save and cancel return to the prior list URL. Errors preserve form/dialog context. Successful mutations refresh EventsContext so customer catalog pages reflect the same server state. API retry is explicit; non-idempotent creates are never automatically retried.

Organizer routes wait for profile restoration and reject customer roles with an app-owned access message. Login returns to a permitted requested route, otherwise to the role's home. Registration offers customer and organizer roles; it does not offer ADMIN.

Organizer desktop/mobile navigation and footer omit customer event browsing. Event names in the organizer catalog link to editing. Optional booking opening times use native datetime-local controls with an explicit IST label; preserve them during edits and send null only when cleared. EventService's `bookingOpen` state determines the scheduled customer notice and disabled hold action. BookingService must preserve both opening fields in its availability response. A scheduled event must not be labeled sold out merely because its publicly available seats are temporarily zero.

Forms own validation with noValidate, errors associated to field IDs, first-error focus, duplicate-submit prevention, and unsaved-change protection. Native date/time popup layout and locale are delegated to the platform. Existing en-IN date/currency formatters remain canonical. Dialogs use showModal, Escape, native focus trapping, and focus restoration. Loading/empty/error/retry states must be visible in lists, forms, and attendee views. Browser tests cover customer regression and organizer CRUD, failure recovery, role denial, narrow viewport, and session restoration.
