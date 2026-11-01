# Login Log Analyzer

A small first cybersecurity project in Java. It reads a practice sign-in log, counts failed logins by source address, and flags addresses that meet a repeat-failure threshold. It uses only Java's standard library.

## Open and run

Run from a terminal in the project folder:

```text
javac LoginLogAnalyzer.java
java LoginLogAnalyzer practice-log.txt 3
```

The final `3` is the repeat-failure threshold. Omit the log path and threshold to use `practice-log.txt` and a threshold of `3`.

## Log format

One event per line, with exactly three comma-separated fields:

```text
timestamp,address,result
2026-10-30T09:00:00Z,198.51.100.23,FAILED
2026-10-30T09:01:00Z,203.0.113.9,SUCCESS
```

`result` must be `FAILED` or `SUCCESS` (case-insensitive). Blank lines and lines beginning with `#` are ignored. Rows with missing fields or another result value are skipped and reported. A failed event is counted once; a successful event is not.

The addresses in the included sample use documentation-only IP ranges. They are fictional examples, not real attack records.

## How it works

1. `Files.newBufferedReader` reads the file one line at a time, so the program does not need to load the whole log into memory.
2. `split(",", -1)` separates the timestamp, address, and result. The program checks the fields and skips malformed rows.
3. A `HashMap<String, Integer>` stores each address and its failed-attempt count. `merge` adds one to the current count.
4. Successful events are ignored for the failure counts. The results are sorted by count, largest first.
5. Any address with a count at or above the threshold is marked `REPEATED FAILURES`.

## Sample result

With the included file and default threshold, `203.0.113.9` has 4 failures and `198.51.100.23` has 3, so both are flagged. `192.0.2.44` has 2 and is not flagged. There are 9 failed events altogether.

## Interview-ready explanation

> I wrote a Java log analyzer that reads sign-in events line by line and groups failed attempts by source address with a hash map. It ignores successful logins, skips malformed records, and flags an address when its failure count reaches a configurable threshold. I tested it with a small fictional log and checked that the per-address counts and total matched the input. It is a learning demo, not a production intrusion detector; real systems need richer log parsing, time windows, alert tuning, and safeguards against false positives.

## MITRE ATT&CK mapping

The repeat-failure detection maps to **T1110 Brute Force** — an attacker guessing passwords against an authentication interface. Counting failed logins per source address and flagging repeat offenders is the log side of that technique: it surfaces the brute-force noise that precedes a successful login.

This project is the log-analysis side; the Password Strength Checker sibling project defends the credential side (NIST 2025 scoring + private HIBP breach check).

## Try these changes

* Change one `FAILED` result to `SUCCESS` and predict how both totals will change.
* Add another failed line for an existing address and see if its count crosses the threshold.
* Run with threshold `5` and compare which addresses are flagged.
* Add a malformed line such as `not,a,valid,row,format` and observe how it is handled.

## License

Personal learning project.
