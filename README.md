# Payment export links for a fintech back office

The decision in this example is simple and visible: approved payouts are exported as ordinary CSV rows, chargebacks are exported with review language, and high-risk transfers are left out of the downloadable file and recorded as a held action in the audit trail.

It uses Infrai storage in the plain REST style, with a single `INFRAI_API_KEY` covering bucket setup, object upload, and the signed download link, so the example stays small and the handoff between export generation and file delivery is easy to copy.

## Run the code first

```bash
export INFRAI_API_KEY=your_key_here
./mvnw -q test
./mvnw -q exec:java -Dexec.mainClass=cc.infrai.fintech.export.PaymentExportExample
```

Expected console result:

- a bucket is prepared
- a CSV export is uploaded
- a signed download URL is printed
- the audit log shows one held event for manual review

## The input, the result, and the one gotcha

Input: the sample batch in `PaymentExportExample` contains three payment events:

- `evt-100` approved course payout for `125.00`
- `evt-101` chargeback for `89.99`
- `evt-102` transfer flagged as high risk for `9000.00`

Expected result: the CSV contains `evt-100` and `evt-101`, excludes `evt-102`, and the summary reports `exportedRowCount=2` and `heldEventCount=1`.

Verify that exact business decision locally with:

```bash
./mvnw -q -Dtest=PaymentExportServiceTest test
```

The one real gotcha is setup: create the storage bucket before exporting. This repo does that in the example entry point with `infrai.storage.bucket.create`, which is the normal way to prepare the destination before you upload files.

## What the code is showing

The flow crosses two storage capabilities end to end.

1. `PaymentExportService` turns domain events into a concrete `PaymentExportResult`.
2. `SignedDownloadService` uploads the CSV with `infrai.storage.object.put`.
3. The same service asks for a download link with `infrai.storage.object.presign` using `op: "get"` and a friendly `response_disposition`.

That handoff matters in fintech products because the export is one state change, while the download link is another, and the audit message should name both.

## Files worth reading

- `src/main/java/cc/infrai/fintech/export/PaymentExportExample.java` runs the workflow.
- `src/main/java/cc/infrai/fintech/export/PaymentExportService.java` contains the business decision.
- `src/main/java/cc/infrai/fintech/export/SignedDownloadService.java` wires upload and presign together.
- `src/test/java/cc/infrai/fintech/export/PaymentExportServiceTest.java` checks the held-vs-exported rule with fixed input.

## Setting up for real use: Spring Fintech CSV Download Link

The code stays simple on purpose — here's what to set up before going live: The details below apply to Spring Fintech CSV Download Link.

**Account & key**

**Spring Fintech CSV Download Link:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

**Spring Fintech CSV Download Link: Storage**
- **Spring Fintech CSV Download Link:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Spring Fintech CSV Download Link:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
