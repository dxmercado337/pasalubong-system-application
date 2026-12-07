# CS 212 Finals: To-Do List (Big Hero Six, 9666)

Sources checked: Finals task guide, MidAct 1A–1D, the Console Prototype Overview, the QnA guide, `pasalubong.sql`, and the code in this repo. The repo is the same as `Team-BigHeroSix-212MidApp.zip` apart from line endings.

The steps are in dependency order. Finish each phase before starting the next, because later steps build on earlier ones. Items marked **[DECIDE]** need a team decision first.

**The midterm papers (1A–1D) are drafts, not the source of truth.** Their ERDs, DDL, query screenshots, UI list and CRUD matrix all need revising to match the final database and app. The final document must not reuse their content unchanged.

---

## Phase 1: Finalize the data model (Finals Task 1)

1. **[DECIDE] Add login credentials.** The finals require vendors and customers to log in. Right now "login" is only typing an ID, and no table stores passwords. The 1A ERD had `passwordhash` on CUSTOMER; it was dropped later. Add a password column (hashed) to both `customer` and `vendor`, and decide whether users log in by ID, email, or contact number.
2. **[DECIDE] Define the payment rules.** These are needed before any payment code. From 1C, online payment is QRPH or Debit/Credit Card (paid before pick-up) and Cash-in-Hand is paid at pick-up. Still undecided:
   - Is the payment method chosen at checkout or when paying later?
   - Can a paid order still be modified or cancelled? If cancelled, what happens to the payment?
   - Payment deadline, e.g. online payment must be done at least X hours before pick-up.
   - How "paid" is stored. Today `paymentdate IS NOT NULL` means paid, and `paymentmethod` is NULL until then.
3. **[DECIDE] Set the order status list.** The data uses `In Progress`, `Completed` and `Cancelled`. `VendorDAO.viewPendingOrders` also looks for `'Pending'`, which never occurs. Choose the final list (for example, add `Ready for Pick-up` if wanted) and use only those values everywhere.
4. **[DECIDE] Decide whether one order can span several stalls.** The cart accepts products from different vendors in one order, so a single order would have several pick-up places. The 1A ERD had a STALL–PREORDER relationship (`stallpre`) that was dropped in 1C. Either limit each order to one stall in the app, or add `stallid` to `preorder`.
5. **Make the ERD and the physical database match.** Pick one name for each item and use it in both:
   - customer `fullname` (ERD) vs `name` (DB)
   - `dateregistered` (ERD) vs `dateresgistered` (DB). The DB spelling is a typo; fixing it means updating the Java queries too.
   - stall `address` (ERD) vs `stalladdress` (DB)
   - preorder `orderdatetime` (ERD) vs `preorderdatetime` (DB)
   - the new password and payment columns from steps 1–2
6. **Replace the 1A CREATE TABLE screenshots in the final document.** They have errors that the actual DB does not have, so use the dump's real DDL instead:
   - `UNIQUE` on `preorder.customerid`, which would allow only one order per customer
   - `UNIQUE` on `preorderdetail.preorderid` and on `preorderdetail.productid`
   - `UNIQUE` on `stall.vendorid`
   - `vendor.dateapproved NOT NULL`, while unverified vendors have NULL
7. **Add CHECK constraints** (integrity constraints, Finals item 2):
   - `quantity > 0`
   - `unitprice >= 0` and `unitpriceatorder >= 0`
   - `orderstatus` and `paymentmethod` limited to the allowed values
   - `pickupdatetime > preorderdatetime`
   - `accountstatus` limited to the allowed values
8. **Use MySQL, not MariaDB.** The spec says MySQL, but the current dump comes from MariaDB 10.4 (phpMyAdmin/XAMPP). Build and export the final DB in MySQL 8 (MySQL80 is installed on this PC, port 3308) and check that it imports cleanly.

## Phase 2: Sample data and database objects (Finals Task 3)

9. **Regenerate the sample data so it is realistic and testable:**
   - The 5 `In Progress` orders all had pick-up dates by Nov 28, 2026, so none can be modified, paid or picked up today. Add orders whose pick-up dates fall after the presentation date.
   - Include unpaid online orders, unpaid Cash-in-Hand orders, paid-but-not-picked-up orders, completed orders and cancelled orders, so every finals feature has data to show.
   - 1B's output shows vendors 10007–10011 (Grace Del Rosario, Mateo Pascual, and others) and products that are not in the current dump. Either add them or reshoot the 1B screenshots.
   - Preorder IDs use two formats (`9401` and `934260001`), and `AUTO_INCREMENT` is set to 934260006. Pick one format.
   - 4 order lines have `unitpriceatorder` ≠ the current `unitprice`. That is fine if a price changed after the order, but be ready to explain it.
   - Add more customers, vendors and products. "Substantial" data likely means more than 10 customers, 6 vendors and 20 products.
   - Fill in the new password and payment columns.
10. **Create at least one view.** Suggestion: `vw_order_summary` (order header + customer + stall/vendor + computed total + paid/unpaid), used by both history screens.
11. **Create at least one user-defined function.** Suggestion: `fn_order_total(preorderid)`, or `fn_can_modify(preorderid)` for the 2-hour rule.
12. **Create at least one stored procedure.** Suggestions: `sp_pay_order(...)` and/or `sp_mark_picked_up(...)`, each validating and updating in one place.

## Phase 3: Java application (Finals Task 4)

13. **Include the database driver in the project.** The IntelliJ `.iml` points to `~/Downloads/mysql-connector-j-26.10.0/...`, so the project breaks on any other PC. Put `mysql-connector-j-26.10.0.jar` in a `lib/` folder inside the project, reference it with a relative path, and commit the IntelliJ project files (`.iml`, `.idea`) with a `.gitignore`.
14. **`DBConnection`:** match the final MySQL settings (port, user, password).
15. **Add a main portal.** 1C shows one entry menu (Login as Customer / Login as Vendor / Register). Today there are two separate `main()` programs.
16. **Login for both roles** with password checking (from step 1). Reject unverified vendors where the rules require it.
17. **Customer: pay for orders.** New feature, following the step 2 rules. Validate that the order belongs to this customer, is not cancelled or completed, is not already paid, and is within the deadline. Use the stored procedure from step 12.
18. **Customer: order history with filters and detail levels.** Today it shows one flat list of every line, with no totals and no payment info. Needed:
    - A summary list (one row per order: total, status, payment) with filters for status, date range and paid/unpaid
    - Drill into one order to see its items
    - Use the view from step 10
19. **Customer checkout:** remove the "NO PAYMENT REQUIRED YET" midterm wording and apply the payment-method choice (step 2) and the single-stall rule (step 4).
20. **Vendor: mark orders as picked up and record payments.** New feature, matching 1C UI-06:
    - Set `Completed`
    - Record `paymentdate` for Cash-in-Hand
    - Block completion if an online order is unpaid
    - Only allow orders from the vendor's own stall
21. **Vendor: view customer orders with filters and detail levels.** Today only "pending" is shown, using the wrong `'Pending'` status. Needed:
    - Filter by status, pick-up date or date range, customer, product and payment status
    - Show order totals
    - Drill into one order to see items and customer contact details
22. **Fix the input bugs found in testing:**
    - Vendor app: any bad input (a letter where a number is expected) closes the whole app, because the `catch` is outside the menu loop.
    - Customer app: a badly formatted pick-up date also closes the app (`DateTimeParseException` is not caught inside the loop). Number errors show as "RULE VALIDATION ERROR".
    - Adding the same product to the cart twice crashes checkout with a duplicate primary-key error on `preorderdetail`. Merge the quantities instead.
    - Pick-up time is not checked against the stall's operating hours.
23. **Vendor: let the database assign product IDs.** `postProduct` computes the new ID with `MAX(productid)+1` instead of using `AUTO_INCREMENT`, which can clash. Also show a clear message for a duplicate product name.
24a. **Add real Delete (D) operations.** *Decided: implement all three candidates below.* 1C's CRUD matrix has no D column at all: every delete was replaced with a soft update. Keep soft deletes where history matters (cancelling an order, `isactive = 0` on products that have been ordered), but add actual `DELETE`s where nothing needs to be kept:
    1. Customer: remove one item from an `In Progress` order (`DELETE FROM preorderdetail`). If it was the last item, cancel the order instead.
    2. Vendor: delete a product that has never been ordered. The FK `ON DELETE RESTRICT` blocks deleting ordered products, so for those, fall back to `isactive = 0` and tell the vendor why.
    3. Customer or vendor: delete their own account only if it has no orders, stalls or products (FKs restrict this otherwise). A vendor application still in `Ongoing Verification` is a natural case.
    Use the FK rules from the QnA guide, which were designed for this (e.g. deleting a `preorder` cascades to its `preorderdetail` rows).

    Each delete needs a confirmation prompt and a clear message when a foreign key blocks it.
24. **[DECIDE] Handle the 1C screens that were never built.** UI-01 registration, UI-05 stall create/update and UI-07 profile settings are in the 1C CRUD matrix but not in the code. Build them, or remove them from the revised CRUD matrix (step 27).
25. **Use the view, function and procedure from the Java code** (Finals item 3), e.g. `CallableStatement` for the procedure and `SELECT ... FROM vw_...`.
26. *(Nice to have)* Use `BigDecimal` instead of `double` for money.

## Phase 4: Project document (`Team-BigHeroSix-212FinProject.pdf`)

27. **Rewrite the CRUD analysis and CRUD matrix (in 1C format)** so they match exactly what the final app does. Problems in the 1C version:
    - The matrix has only C, R and U columns. Add a **D** column, filled from step 24a.
    - It lists screens that were never built (UI-01, UI-05 stall, UI-07; see step 24) and misses the new pay, pick-up and history screens.
    - Figure 3 (UI-02) and Figure 8 (UI-07) reuse the wrong screenshots. All screenshots in 1C are mock-ups, so retake them from the running app.
    - The "Consolidated CRUD Matrix" in the Prototype Overview docx disagrees with 1C (for example, it gives stall C, R, U). Merge them into one version.
    - Keep the remarks explaining which operations are soft deletes and why.
27a. **Revise the other midterm content that goes into the final document:**
    - 1A: ERD (has `passwordhash`, the `stallpre` relationship) and DDL screenshots (step 6)
    - 1B: query screenshots show data that doesn't exist in the dump (step 9). Rerun the queries on the final data.
    - 1C: relational schema diagram (step 5)
    - 1D: the "Schema Changes Log" is empty and the page still says "ALMOST DONE". Write the real changes log since 1A, including the Phase 1 changes.
28. **Data design:** the final ERD and relational schema from Phase 1.
29. **Implemented features:** a screenshot walkthrough of every feature, using the new sample data.
30. **Formatting:**
    - A4, 1.25 line spacing, 0.75" margins on all sides, page numbers at the bottom
    - Title page with class code 9666, team name and members in alphabetical order
31. **Finish Part 2 of the QnA guide**, which still has empty explanations for each Java class. Add the new DB objects and features to it for the presentation.

## Phase 5: Package and submit

32. **Export `BigHeroSixFin.sql`** as one file containing schema, data, views, functions and procedures (`mysqldump --routines --triggers`). Test it by importing into an empty MySQL server.
33. **Zip `Team-BigHeroSix-212FinProject.zip`** with the driver inside. Test it by unzipping on another PC, opening it in IntelliJ, and running it against the imported SQL file.
34. **PeAR (hardcopy, due before the presentation):**
    - Members listed alphabetically, last name first
    - Detailed accomplishments that justify each percentage
    - Wet signatures
