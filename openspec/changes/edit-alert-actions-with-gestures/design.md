# Design

## Context

`AlertActionEditor` keeps an ordered draft and passes it to `save` on Save changes. Its dialog addresses rows by index.

## Goals / Non-Goals

Support direct manipulation while preserving scrolling and dialog access. Keep alert execution and persistence unchanged.

## Decisions

- Start vertical reordering from a visible drag handle. This leaves ordinary vertical motion on the row available for scrolling. Preview the insertion point and scroll near viewport edges so long lists remain usable.
- Recognize horizontal swipes in both directions. Once a gesture owns the pointer, suppress competing gestures and taps. Show removal feedback and snap back on cancellation or insufficient travel.
- Track each row by stable identity during movement. Resolve its current index on drop or deletion. Apply one draft update on completion so cancellation requires no rollback.
- Keep Move up, Move down and Remove in the dialog for users who cannot perform gestures. Update the editor hint to explain both paths.

## Risks / Trade-offs

A handle uses row space but avoids accidental moves during scrolling. Test narrow screens and long lists. Verify that swiping after reordering targets the visible row and that adjacent rows inherit no swipe state.
