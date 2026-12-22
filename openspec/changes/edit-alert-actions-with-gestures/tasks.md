# Tasks

## 1. Alert action editor

- [x] 1.1 Give draft rows stable identities and add drag handles, insertion feedback and edge scrolling. Commit the move on drop.
- [x] 1.2 Add left and right swipe removal with visual feedback. Reset incomplete gestures and prevent competing taps, moves and deletions.
- [x] 1.3 Update the hint and retain dialog controls and explicit Save changes behavior.

## 2. Verification

- [x] 2.1 Add UI tests for moves in both directions across several rows, both swipe directions and deletion after a move.
- [x] 2.2 Cover canceled gestures, short swipes, scrolling, tap-to-edit and dialog alternatives. Check long lists on a narrow screen.
- [x] 2.3 Verify gestures leave saved settings untouched until Save changes. Reopen Settings and check notification order after saving. Run the existing action order and backup tests.
