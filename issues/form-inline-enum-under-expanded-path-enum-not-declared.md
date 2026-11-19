# An inline enum form field under a path whose enum parameter is expanded refers to a class that is never generated

**Status:** open. Found 2026-11-19 while testing enums of mixed JSON values.
**Confirmed:** 2026-11-19 by the subagent that found it, with a plain `type: string` path enum; not reproduced
again since, and no golden pins it (the golden that hit it was changed to put the form body on another path).
**Stage:** compile
**Impact:** not counted in the corpus.
**Source spec valid:** yes.

## Symptom

A path parameter that is an enum is generated as one class per member (`sms.fast`, `sms._1`). When an operation on
that path has a form body with an inline enum field, the generated code refers to the enum as
`Sms.ModePath.Post.Body.Flag`, while the class is declared under each member class (`Sms.Fast.Post.Body.Flag`):
`Unresolved reference`.

## Root cause

Not investigated.

## Correct final API

To be proposed, with a reproducer first.
