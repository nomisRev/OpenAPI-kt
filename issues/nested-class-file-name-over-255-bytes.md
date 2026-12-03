# A class nested deeply enough has a class file name over 255 bytes, which no common file system can write

**Status:** open. Found on 2026-12-03 when microsoft.com:graph was compiled with a 16 GB heap and a 900 s limit; before, its compilation ran out of time (census of 2026-11-25: `compile=timeout`) and never got as far as writing this class.
**Confirmed:** run: `./gradlew :exploration:run --args="--jobs 1 --timeout 120 --retry-heap 16g --retry-timeout 900 --filter microsoft.com:graph --output <census dir>"`, `compile.log` of `cb0f197c9832ed0801d0`. The lengths below are measured over the `classes` directories of `exploration/build/census-2026-12-03`.
**Stage:** compile (the generated sources are valid Kotlin; the compiler fails writing its output)
**Impact:** 1 of 1,548 documents fails (microsoft.com:graph). 4 documents have a class file name over 200 bytes (microsoft.com:graph 252 written and 278 refused, gambitcomm.local:mimic 209, vtex.local:Search-API 208, googleapis.com:displayvideo 202); 44 have one over 143 bytes, the limit of an eCryptfs home directory.
**Source spec valid:** yes

## Symptom

```
error: error while writing …/classes/io/github/nomisrev/openapi/generated/api/Drives$DriveIdPath$Items$DriveItemIdPath$Workbook$Worksheets$WorkbookWorksheetIdPath$Charts$WorkbookChartIdPath$Series$WorkbookChartSeriesIdPath$Points$MicrosoftGraphItemAtIndex$IndexPath$Get$Response$Status2XX$Body$CasemicrosoftGraphWorkbookChartPoint.class
```

The file name is 278 bytes. APFS, ext4, NTFS and most other file systems allow 255 for one name, so the build fails on
every machine, whatever its memory. (macOS reports it as "Permission denied".)

## Cause

A class file is named after the whole chain of classes it is nested in, joined with `$`. The client nests one class
per path segment and path parameter, then the method, `Response`, the status, `Body` and the union case. The name
above is 14 classes for the path (`Drives` … `MicrosoftGraphItemAtIndex`, `IndexPath`) and 5 more for the response
case. Nothing bounds the sum of their names. The same nesting
is what makes one file per first path segment grow without bound
([one-file-per-first-path-segment-grows-without-bound.md](one-file-per-first-path-segment-grows-without-bound.md)).

Memory is a separate matter and no cause of this failure. The other documents the census of 2026-12-03 could not
compile in a 1 GB heap all compile in 2 GB: openbankingproject.ch in 83 s, github.com:ghec in 42 s, amazonaws.com:ec2
in 31 s, mist.com in 26 s, each with a peak of about 2.5 GB of process memory. The census now runs such a document a
second time with a larger heap and counts it (`compile-retried`, `53e5a64f`).

## What we want

Every class the generator writes has a binary name whose last part fits a file name, for any path depth. To decide:
where the nesting is cut. Options, not decided:

1. Declare the types of an operation (`Response`, its statuses, bodies, inline models) outside the path classes, under
   a name of their own, and keep only the path steps nested. The call `client.drives.driveId(id).items…get()` stays
   the same; the type names change.
2. Keep the nesting and shorten only what would not fit (a hash suffix). Names become unpredictable exactly for the
   deepest operations.
3. Report an error that names the operation, as the JVM slot limits were before `7091b290`. Honest, but the document is
   valid.

## Proof

A renderer test that generates and compiles a path of 14 segments with an inline union response, and asserts that it
compiles and that no class file name is over 255 bytes; the census run above for microsoft.com:graph.
