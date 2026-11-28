---
version: alpha
name: StageFront
description: Live event discovery and a shared organizer workspace in the existing StageFront visual language.
colors:
  canvas: '#f4f1e8'
  paper: '#fffdf7'
  ink: '#101812'
  forest: '#173a2a'
  coral: '#ff6847'
  lime: '#d5fa79'
  muted: '#687069'
  line: '#d8dbd1'
  danger: '#ba3c2d'
  success: '#207a4b'
typography:
  display:
    fontFamily: 'Outfit, system-ui, sans-serif'
  sans:
    fontFamily: 'Geist, system-ui, sans-serif'
rounded:
  DEFAULT: '12px'
  panel: '16px'
spacing:
  page-max: '1180px'
  section-gap: '48px'
components:
  button: {}
  field: {}
  dialog: {}
  table: {}
---

# StageFront Design System

## Overview

### Creative North Star

A live-event ticket and the practical desk behind the show. Customer pages carry expressive posters; organizer pages use a calm event ledger with the same strong typography and forest/coral accents.

### Product context and register

English web app for customers and organizers; existing date and INR formatting uses en-IN. Native date/time inputs accept platform locale and controls. No Japan-market requirement is established. The organizer workspace is an operating surface, with natural document scrolling and responsive lists/forms. Preserve the established customer visual world. Avoid unrelated dashboard templates and invented business metrics.

Token ownership: Frontend/src/index.css is the runtime source of truth. This file documents its existing :root variables; it does not generate CSS. Organizer rules consume those variables. Font families are loaded by the existing frontend HTML.

## Colors

Canvas and paper distinguish page and work surface. Forest/ink carry primary actions; coral marks the brand; lime accents the organizer workspace and available inventory. Danger is reserved for deletion and errors. Status always has a text label. Scrollbar tokens inherit line, forest, and canvas. Forced colors revert to system rendering.

## Typography

Outfit is the display face; Geist is used for controls and text. Organizer headings use restrained sizes and tracking no tighter than -0.04em. Tabular numerals align inventory counts. Preserve customer typography outside the changed flows.

## Layout

Reuse container-shell (1180px maximum), page-wrap, navbar, footer, and button classes. Organizers use a horizontal inventory summary, an event table, and separate create/edit/attendee routes. Forms use two columns on desktop and one on mobile. The table owns horizontal overflow; the document owns vertical scrolling. No viewport-height form containers.

## Elevation & Depth

Use paper surfaces and line borders for work areas. Keep existing header elevation. Dialogs use a dim backdrop with a single foreground surface. No nested dashboard cards.

## Shapes

Controls use the existing 12px radius; organizer panels use 16px. Pills are reserved for role and event category labels. Lucide icons keep the existing stroke style.

## Components

### Foundational visual states

Reuse the app spinner with stable loading regions, inline form-alert errors, and empty-state styling. Hover and focus remain visible. Disabled actions retain their labels and explain blocked deletion. Reduced motion disables incidental transitions.

### Buttons and actions

Existing button emphasis and semantic variants are canonical. Create/save use dark; secondary actions use outline/text; delete uses danger only at final confirmation. Busy labels keep a minimum width and block duplicate submissions.

### Navigation and data display

Role-aware Navbar and RequireAuth own navigation and access feedback. Customer landing stays intact. Organizers land on /organizer. Event list search and pagination persist in URL parameters. Table headers are semantic and actions have text labels. Attendees show only fields returned by the API.

Organizers have only the Manage events destination; customer catalog navigation is omitted from their header, mobile menu, and footer. Organizer event titles open editing. Scheduled booking notices reuse existing service-notice, category status, and secondary text styles; the opening date/time is labeled in IST and is distinct from a sold-out state.

### Forms and overlays

EventFormPage owns create/edit validation; FormField associates labels, hints, and errors. Native date/time controls are deliberate platform-owned variants. ConfirmationDialog uses native modal dialog behavior, focus restoration, and a focused safe action. Unsaved form navigation requires confirmation through the same primitive; document unload uses beforeunload. Save failures preserve the draft.

### Iconography

Lucide React, typically 16–22px, paired with visible action labels. Icon-only controls have accessible names and titles.

### Motion

Use the existing ease token for short feedback transitions. Organizer inventory bars communicate counts. No decorative page animations are required for routine management.

### Content and data visualization

Sentence case, explicit actions, INR through formatCurrency, and date/time through the shared event utilities. Summary counts come from actual inventory; they do not claim collected revenue.

## Do's and Don'ts

- Do reuse the established customer visual system and shared API adapters.
- Do label the shared-catalog scope honestly.
- Don't fabricate attendee names, revenue, organizer ownership, or event lifecycle states.
- Don't hide destructive errors in disappearing toasts.
