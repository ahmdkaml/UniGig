# UG-55: Test Cases — My Work Listing (UG-49)

| ID | Scenario | Preconditions / Input | Expected Result |
| :--- | :--- | :--- | :--- |
| TC-55-01 | Assignee ownership isolation | Freelancer A is assigned Gig 1; Freelancer B is assigned Gig 2. Freelancer A calls `GET /api/gigs/my-work?tab=ongoing`. | Only Gig 1 is returned; Gig 2 never appears. |
| TC-55-02 | Ongoing vs. Finished tab split | Freelancer has `IN_PROGRESS`, `DELIVERED`, and `COMPLETED` gigs. | `tab=ongoing` returns only `IN_PROGRESS` and `DELIVERED` (newest first); `tab=finished` returns only `COMPLETED` (newest first). |
| TC-55-03 | Status transitions between tabs | Client requests changes on a `DELIVERED` gig (`DELIVERED -> IN_PROGRESS`), or accepts delivery (`DELIVERED -> COMPLETED`). | After change request, gig remains/returns in `Ongoing`; after acceptance, gig moves from `Ongoing` to `Finished`. |
| TC-55-04 | Assignment & unassignment visibility | Client assigns gig to Freelancer, then later freelancer steps down or client reassigns. | Gig appears in `Ongoing` immediately after assignment and disappears once unassigned/reassigned. |
| TC-55-05 | Empty tab state | Freelancer has 0 gigs in `Ongoing` or `Finished`. | API returns empty page (`content: []`, `totalElements: 0`); UI displays the empty-tab message. |
| TC-55-06 | Pagination (10 per page) | Freelancer has 12 `Ongoing` gigs. | `page=0` returns 10 newest gigs (`totalPages=2`); `page=1` returns remaining 2 gigs. |
| TC-55-07 | Authentication & role authorization | Unauthenticated user, `CLIENT`-only user, `FREELANCER` user, and `BOTH` user request `/api/gigs/my-work` or open My Work route. | Unauthenticated gets `401 Unauthorized`; `CLIENT`-only gets `403 Forbidden`; `FREELANCER` and `BOTH` get `200 OK`. |
| TC-55-08 | UI row actions & details link | Ongoing table renders an `IN_PROGRESS` gig and a `DELIVERED` gig. | `IN_PROGRESS` row shows `"Deliver work"` action; `DELIVERED` row shows `"Waiting for client review"` label; every row links to the gig details page. |