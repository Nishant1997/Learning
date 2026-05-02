# Storage Systems — Block, Object, File, and Tiering

---

## 1. What It Is and the Problem It Solves

Not all storage is the same. Choosing the wrong storage type is expensive (cost, performance, durability). The three primary storage abstractions:

- **Block storage**: raw disk volumes. OS-level block device. Fast, low-latency. Databases and VMs use it.
- **Object storage**: flat namespace of objects (key → bytes). Unlimited scale, cheap, HTTP-accessible. Designed for blobs (images, videos, backups, logs).
- **File storage**: hierarchical filesystem. Shared across multiple servers via NFS/SMB. Legacy-compatible.

And three thermal tiers:
- **Hot**: frequently accessed. Low latency, high cost.
- **Warm**: infrequently accessed. Medium latency, medium cost.
- **Cold/Archive**: rarely accessed. High retrieval latency (minutes/hours), very low cost.

---

## 2. How It Works

### Block Storage

```
OS sees a block device (like a hard disk): /dev/sda
Addressed by block number (LBA — Logical Block Address)
Format with a filesystem (ext4, XFS, NTFS) or use raw for DB

Read/Write path:
  Application → Filesystem (ext4) → Block device driver → Storage (SSD/HDD/SAN/EBS)

Characteristics:
  - Very low latency: NVMe SSD < 100μs; SAN ~100μs–1ms
  - Sequential and random I/O both supported
  - Not inherently shareable (one instance mounts a EBS volume)
  - Only accessible from the attached instance

Use cases: databases (Postgres, MySQL data directory), VM OS disks, transaction logs
```

### Object Storage

```
Flat namespace: bucket + key → object (bytes of any size)

No hierarchy — "/" in key name is cosmetic, not structural:
  s3://my-bucket/images/user/42/avatar.jpg  — "images/user/42/avatar.jpg" is the full key

HTTP API:
  PUT  /bucket/key  + body → store object
  GET  /bucket/key          → retrieve object
  DELETE /bucket/key        → remove
  HEAD /bucket/key          → metadata only (size, ETag, last-modified)

Characteristics:
  - Eventual consistency (historically) → S3 strong consistency since 2020
  - Millisecond to seconds latency for first byte (not for real-time serving)
  - Virtually unlimited scale (exabytes)
  - Very cheap: ~$0.023/GB/month (S3 Standard) vs ~$0.10/GB/month (EBS)
  - Accessible from anywhere via HTTPS — CDN-friendly
  - Immutable by default (PUT or COPY to update; no in-place edit)
  - Versioning, lifecycle rules, replication built-in

Use cases: user uploads (images, documents), backups, data lake raw zone,
           static website assets, log archives, ML training data
```

### File Storage (Network Attached Storage)

```
Shared filesystem mounted by multiple hosts simultaneously:
  Server A ──┐
  Server B ──┼── NFS/SMB → File Server (AWS EFS, Azure Files, NFS server)
  Server C ──┘

Hierarchical: directories, files, permissions (POSIX or Windows ACL)
Read/Write: standard file I/O (fopen, read, write)

Characteristics:
  - Shared access across N servers (unlike EBS which is single-instance)
  - Higher latency than block storage: adds network hop (~1–5ms)
  - Useful for shared config, shared upload staging areas
  - POSIX semantics needed by legacy apps (chmod, flock, atomic rename)

Use cases: shared ML model checkpoints, shared config files for legacy apps,
           CMS media shared across web frontend instances
```

### Storage Tier Comparison

```
Criterion      Block (EBS gp3)    Object (S3 Std)    Object (S3 Glacier)
─────────────────────────────────────────────────────────────────────────
Latency        <1ms               10–200ms           Minutes to hours
Throughput     Up to 1 GB/s       Parallel ✅         Slow (restore needed)
Cost/GB/month  ~$0.08–0.10        ~$0.023             ~$0.004
Max size       64 TB (EBS)        Unlimited           Unlimited
Shared access  No (one EC2)       Yes (HTTP)          Yes
Use case       DB, OS             Blobs, backs, CDN   Archive, compliance
```

### Hot / Warm / Cold Tiering Strategy

```
┌─────────────────────────────────────────────────────────────────┐
│  Life of a video upload:                                         │
│                                                                   │
│  Upload (t=0)    → S3 Standard (Hot)      — fast CDN serving    │
│  After 30 days   → S3 Standard-IA (Warm)  — less frequent access│
│  After 90 days   → S3 Glacier Instant     — rare access          │
│  After 365 days  → S3 Glacier Deep Archive— compliance only      │
│                                                                   │
│  S3 Lifecycle Rule:                                               │
│  {Transition after 30d to Standard-IA}                           │
│  {Transition after 90d to Glacier Instant Retrieval}             │
│  {Expire after 365d}                                             │
└─────────────────────────────────────────────────────────────────┘

Cost comparison for 1 TB stored for 1 year:
  S3 Standard:              $0.023 × 1000 × 12 = $276/yr
  S3 Standard-IA:           $0.0125 × 1000 × 12 = $150/yr
  S3 Glacier Instant:       $0.004 × 1000 × 12 = $48/yr
  S3 Glacier Deep Archive:  $0.00099 × 1000 × 12 = $11.88/yr
```

### Pre-Signed URLs (Secure Upload/Download)

Direct client-to-S3 upload pattern:

```
Client         API Server                 S3
  │──── POST /upload/start ──────────────▶│
  │                                       │ aws s3.generatePresignedUrl(key, expiresIn=300)
  │◀────  { url: "https://s3.aws/...?X-Amz-Signature=..." }
  │
  │──── PUT <pre-signed-url> + file ─────────────────────────────▶ S3
  │◀────────────────────────────── 200 OK ────────────────────────│
  │
  │──── POST /upload/complete ───────────▶│ (notify server upload succeeded)
```

Benefits:
- Client uploads directly to S3 — API server not in the data path (saves bandwidth and cost).
- URL is time-limited and signed — no AWS credentials on client.
- Auto-scales for large file uploads without straining API servers.

### Content Addressing

```
Instead of mutable paths: /upload/banner.png (changes with each update)
Use content hash as key: /objects/sha256:a3f9e...  (immutable)

If content unchanged → same key → CDN cache hit forever (max-age=infinity)
If content changes → new key → new URL → automatic cache busting

Used by: Docker image layers, package managers (npm, Maven), deduplicated backups
```

---

## 3. Available as a Service

| Service | Type | Notes |
|---------|------|-------|
| **AWS EBS** (gp3/io2) | Block | Per-EC2-instance; gp3 = configurable IOPs & throughput without provisioning |
| **AWS S3** | Object | Unlimited scale; lifecycle rules; versioning; replication; intelligent tiering |
| **AWS S3 Glacier** | Archive Object | Deep archive ~$1/TB/month; minutes–hours retrieval |
| **AWS EFS** | File (NFS) | Managed NFS; elastic size; multi-AZ; suitable for shared container volumes |
| **AWS FSx for Lustre** | High-perf parallel FS | ML/HPC workloads; integrates with S3 |
| **Azure Blob** | Object | Hot/Cool/Archive tiers; Blob NFS, Data Lake |
| **GCP Cloud Storage** | Object | Standard/Nearline/Coldline/Archive; strong consistency |
| **GCP Persistent Disk** | Block | Hyperdisk for extreme performance |
| **Cloudflare R2** | Object | S3-compatible; no egress fees (huge cost advantage for CDN-heavy workloads) |
| **MinIO** | Object (OSS) | S3-compatible self-hosted; runs on Kubernetes |

---

## 4. How to Build From Scratch

### Upload Pipeline with Pre-Signed URLs (Spring Boot)

```java
@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private final S3Client s3Client;

    @PostMapping("/start")
    public PresignedUploadResponse startUpload(@RequestBody StartUploadRequest req,
                                                @AuthenticationPrincipal User user) {
        String objectKey = "uploads/" + user.getId() + "/" + UUID.randomUUID() + "/"
                           + sanitize(req.getFileName());

        // Generate a pre-signed PUT URL valid for 5 minutes
        PresignedPutObjectRequest presigned = S3Presigner.create().presignPutObject(b -> b
            .signatureDuration(Duration.ofMinutes(5))
            .putObjectRequest(p -> p
                .bucket("my-upload-bucket")
                .key(objectKey)
                .contentType(req.getContentType())
                .contentLength(req.getFileSizeBytes())
            )
        );

        return new PresignedUploadResponse(
            presigned.url().toString(),
            objectKey
        );
    }

    @PostMapping("/complete")
    public void completeUpload(@RequestBody CompleteUploadRequest req,
                                @AuthenticationPrincipal User user) {
        // Verify object actually exists in S3
        s3Client.headObject(b -> b.bucket("my-upload-bucket").key(req.getObjectKey()));
        // Save metadata to DB
        mediaRepository.save(new Media(user.getId(), req.getObjectKey()));
    }
}
```

### S3 Lifecycle Policy (Terraform)

```hcl
resource "aws_s3_bucket_lifecycle_configuration" "media_lifecycle" {
  bucket = aws_s3_bucket.media.id

  rule {
    id     = "transition-to-cold"
    status = "Enabled"

    transition {
      days          = 30
      storage_class = "STANDARD_IA"
    }
    transition {
      days          = 90
      storage_class = "GLACIER_IR"
    }
    expiration {
      days = 365
    }
  }
}
```

---

## 5. Edge Cases and Failure Modes

| Issue | Cause | Defense |
|-------|-------|---------|
| **S3 LIST performance** | `LIST` on a bucket with 1B objects is slow; prefix scanning required | Organize by date-prefixed key hierarchy; use S3 Inventory for bulk operations |
| **Hot key (S3 partition limit)** | Objects with same key prefix hit the same S3 hash partition (~3500 PUT/s) | Randomize key prefix: `hash(objectId)/path` instead of sequential prefix |
| **Presigned URL too short/long** | Too short: upload fails for large files. Too long: stale URL usable after user logs out | Match expiry to expected upload time + buffer; short-lived for security-sensitive |
| **EBS data not replicated** | EBS volume in one AZ; if AZ fails, volume lost | Use EBS snapshots to S3 (cross-AZ); for HA: use Aurora/RDS Multi-AZ which manages this |
| **Large file upload timeout** | Single HTTP PUT for 5GB file timeouts | Multipart upload (S3 MPU): split into 5MB–5GB parts; upload in parallel; commit with CompleteMultipartUpload |
| **Stale Glacier restore** | Object moved to Glacier; application expects instant access | Monitor lifecycle transitions; cache Glacier objects to Standard-IA on restore; design access patterns to avoid Glacier for operationally accessed data |
| **Object storage eventual consistency (pre-2020)** | Read after write returned old version | S3 now provides strong consistency for all GET/LIST (since Dec 2020). Azure Blob has similar guarantees. |

---

## 6. Interview Tradeoff Q&A

**Q: When would you use object storage vs block storage for a database?**
> Always use block storage for a running database. Databases require random low-latency I/O (seek to specific page, write WAL records), POSIX file semantics (atomic rename, fsync guarantees), and dedicated throughput. Object storage (S3) latency is 10–200ms per request and has no random I/O semantics — you read/write entire objects. That said, some database engines can use object storage for cold data or snapshots: Aurora stores clustered volumes in S3 internally; DuckDB/Iceberg patterns read Parquet from S3 for analytics. Use object storage for persistence and backup; block storage for live operation.

**Q: How would you design a user file upload system for 1 billion files?**
> (1) Pre-signed URL upload pattern: client gets a signed PUT URL from API server; uploads directly to S3 — server not in data path. (2) Metadata in PostgreSQL (fileId, userId, objectKey, size, contentType, status). (3) S3 key design: `{year}/{month}/{day}/{userId}/{uuid}/{filename}` — date prefix prevents hot partition, UUID ensures uniqueness. (4) Post-upload: Lambda triggered by S3 event → validate file (virus scan, content inspection) → update metadata table. (5) Lifecycle rules: Standard → Standard-IA (30d) → Glacier (90d). (6) CDN in front for downloads with pre-signed GET URLs for private files.

**Q: What is the difference between S3 Standard-IA and Glacier?**
> Standard-IA: millisecond access, higher retrieval fee per GB, lower storage cost. For data accessed 1–2 times/month. Glacier Instant Retrieval: millisecond access (same as Standard), even cheaper storage, higher retrieval cost. For quarterly access. Glacier Flexible Retrieval: minutes retrieval (Expedited), hours (Standard), ~12h (Bulk). For yearly access/compliance. Deep Archive: 12–48h retrieval. Cheapest. For 7-year legal hold archives. The cost structure differs: Standard-IA charges per retrieval GB; Glacier charges per retrieval request + GB; Deep Archive is bulk. Choose based on: how often accessed × how much data × retrieval response time requirement.

---

## 7. When NOT to Use These

- **Object storage for database files**: S3 is not a filesystem. Databases need random I/O with strong consistency guarantees per block — object storage can't provide this natively.
- **EFS (NFS) for high-throughput databases**: NFS adds 1–5ms network overhead per I/O operation. Databases that do thousands of IOPs/sec will be severely throttled. Use EBS io2 or local NVMe.
- **Glacier for frequently accessed data**: retrieving from Glacier costs money per request + retrieval fee + time. If you're routinely accessing "archived" data, you've miscategorized it.
- **Storing large binary files in a relational database**: storing BLOBs in Postgres/MySQL creates bloat, slows backups, and prevents CDN serving. Store files in S3; store only the metadata URL in the database.
