-- =====================================================================
-- PA-Salubong Pre-Order System -- Database Schema (Revised Midterm 1A)
-- Team Big Hero Six | CS 212 Information Management | Class Code 9666
-- Target DBMS: MySQL 8.0 (also runs on MariaDB 10.4+ / XAMPP)
-- =====================================================================

DROP DATABASE IF EXISTS pasalubong;
CREATE DATABASE pasalubong CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE pasalubong;

-- ---------------------------------------------------------------------
-- CATEGORY: fixed list of product groupings
-- ---------------------------------------------------------------------
CREATE TABLE category (
    categoryid    INT          NOT NULL AUTO_INCREMENT,
    categoryname  VARCHAR(50)  NOT NULL,
    PRIMARY KEY (categoryid),
    UNIQUE KEY uq_category_name (categoryname)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- VENDOR: merchant account; must be Verified before selling
-- ---------------------------------------------------------------------
CREATE TABLE vendor (
    vendorid        INT           NOT NULL AUTO_INCREMENT,
    ownername       VARCHAR(100)  NOT NULL,
    email           VARCHAR(100)  NOT NULL,
    passwordhash    CHAR(64)      NOT NULL,
    contactno       CHAR(11)      NOT NULL,
    accountstatus   VARCHAR(25)   NOT NULL DEFAULT 'Ongoing Verification',
    dateregistered  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    dateapproved    DATETIME      NULL,
    PRIMARY KEY (vendorid),
    UNIQUE KEY uq_vendor_email (email),
    UNIQUE KEY uq_vendor_contactno (contactno),
    CONSTRAINT chk_vendor_email   CHECK (email LIKE '%_@_%._%'),
    CONSTRAINT chk_vendor_contact CHECK (contactno REGEXP '^09[0-9]{9}$'),
    CONSTRAINT chk_vendor_status  CHECK (accountstatus IN ('Ongoing Verification', 'Verified', 'Rejected')),
    -- only a Verified vendor has an approval date, and it cannot come before registration
    CONSTRAINT chk_vendor_approval CHECK (
        (accountstatus = 'Verified' AND dateapproved IS NOT NULL AND dateapproved >= dateregistered)
        OR (accountstatus <> 'Verified' AND dateapproved IS NULL))
) ENGINE = InnoDB AUTO_INCREMENT = 10001;

-- ---------------------------------------------------------------------
-- CUSTOMER: tourist / buyer account
-- ---------------------------------------------------------------------
CREATE TABLE customer (
    customerid      INT           NOT NULL AUTO_INCREMENT,
    fullname        VARCHAR(100)  NOT NULL,
    email           VARCHAR(100)  NOT NULL,
    passwordhash    CHAR(64)      NOT NULL,
    contactno       CHAR(11)      NOT NULL,
    dateregistered  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (customerid),
    UNIQUE KEY uq_customer_email (email),
    UNIQUE KEY uq_customer_contactno (contactno),
    CONSTRAINT chk_customer_email   CHECK (email LIKE '%_@_%._%'),
    CONSTRAINT chk_customer_contact CHECK (contactno REGEXP '^09[0-9]{9}$')
) ENGINE = InnoDB AUTO_INCREMENT = 11001;

-- ---------------------------------------------------------------------
-- STALL: physical pick-up point owned by a vendor (a vendor may own many)
-- ---------------------------------------------------------------------
CREATE TABLE stall (
    stallid       INT           NOT NULL AUTO_INCREMENT,
    stallname     VARCHAR(100)  NOT NULL,
    stalladdress  VARCHAR(255)  NOT NULL,
    opentime      TIME          NOT NULL,
    closetime     TIME          NOT NULL,
    isactive      TINYINT(1)    NOT NULL DEFAULT 1,
    vendorid      INT           NOT NULL,
    PRIMARY KEY (stallid),
    UNIQUE KEY uq_stall_name (stallname),
    CONSTRAINT chk_stall_hours  CHECK (closetime > opentime),
    CONSTRAINT chk_stall_active CHECK (isactive IN (0, 1)),
    CONSTRAINT fk_stall_vendor FOREIGN KEY (vendorid) REFERENCES vendor (vendorid)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 201;

-- ---------------------------------------------------------------------
-- PRODUCT: pasalubong item sold at one stall
-- ---------------------------------------------------------------------
CREATE TABLE product (
    productid    INT            NOT NULL AUTO_INCREMENT,
    productname  VARCHAR(100)   NOT NULL,
    unitprice    DECIMAL(10,2)  NOT NULL,
    isactive     TINYINT(1)     NOT NULL DEFAULT 1,
    stallid      INT            NOT NULL,
    categoryid   INT            NOT NULL,
    PRIMARY KEY (productid),
    -- two stalls may sell items with the same name, but not one stall twice
    UNIQUE KEY uq_product_stall_name (stallid, productname),
    CONSTRAINT chk_product_price  CHECK (unitprice > 0),
    CONSTRAINT chk_product_active CHECK (isactive IN (0, 1)),
    CONSTRAINT fk_product_stall FOREIGN KEY (stallid) REFERENCES stall (stallid)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_product_category FOREIGN KEY (categoryid) REFERENCES category (categoryid)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 101;

-- ---------------------------------------------------------------------
-- PREORDER: order header; one order is picked up at exactly one stall
-- ---------------------------------------------------------------------
CREATE TABLE preorder (
    preorderid        INT          NOT NULL AUTO_INCREMENT,
    preorderdatetime  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    pickupdatetime    DATETIME     NOT NULL,
    orderstatus       VARCHAR(20)  NOT NULL DEFAULT 'In Progress',
    pickedupdatetime  DATETIME     NULL,
    cancelledby       VARCHAR(10)  NULL,
    customerid        INT          NOT NULL,
    stallid           INT          NOT NULL,
    PRIMARY KEY (preorderid),
    CONSTRAINT chk_preorder_status CHECK (orderstatus IN ('In Progress', 'Ready for Pickup', 'Completed', 'Cancelled')),
    CONSTRAINT chk_preorder_schedule CHECK (pickupdatetime > preorderdatetime),
    -- only a Completed order has an actual pick-up time
    CONSTRAINT chk_preorder_pickedup CHECK (
        (orderstatus = 'Completed' AND pickedupdatetime IS NOT NULL AND pickedupdatetime > preorderdatetime)
        OR (orderstatus <> 'Completed' AND pickedupdatetime IS NULL)),
    -- only a Cancelled order says who cancelled it
    CONSTRAINT chk_preorder_cancelled CHECK (
        (orderstatus = 'Cancelled' AND cancelledby IN ('Customer', 'Vendor'))
        OR (orderstatus <> 'Cancelled' AND cancelledby IS NULL)),
    CONSTRAINT fk_preorder_customer FOREIGN KEY (customerid) REFERENCES customer (customerid)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_preorder_stall FOREIGN KEY (stallid) REFERENCES stall (stallid)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 50001;

-- ---------------------------------------------------------------------
-- PREORDERDETAIL: line items of an order (weak / associative entity)
-- ---------------------------------------------------------------------
CREATE TABLE preorderdetail (
    preorderid        INT            NOT NULL,
    productid         INT            NOT NULL,
    unitpriceatorder  DECIMAL(10,2)  NOT NULL,
    quantity          INT            NOT NULL,
    PRIMARY KEY (preorderid, productid),
    CONSTRAINT chk_detail_price CHECK (unitpriceatorder > 0),
    CONSTRAINT chk_detail_qty   CHECK (quantity > 0),
    -- a line item cannot exist without its order
    CONSTRAINT fk_detail_preorder FOREIGN KEY (preorderid) REFERENCES preorder (preorderid)
        ON UPDATE RESTRICT ON DELETE CASCADE,
    CONSTRAINT fk_detail_product FOREIGN KEY (productid) REFERENCES product (productid)
        ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- PAYMENT: one payment record per order, created at checkout
-- ---------------------------------------------------------------------
CREATE TABLE payment (
    paymentid      INT            NOT NULL AUTO_INCREMENT,
    preorderid     INT            NOT NULL,
    paymentmethod  VARCHAR(20)    NOT NULL,
    paymentstatus  VARCHAR(10)    NOT NULL DEFAULT 'Pending',
    amount         DECIMAL(10,2)  NULL,
    referenceno    VARCHAR(30)    NULL,
    paiddatetime   DATETIME       NULL,
    PRIMARY KEY (paymentid),
    UNIQUE KEY uq_payment_preorder (preorderid),
    UNIQUE KEY uq_payment_reference (referenceno),
    CONSTRAINT chk_payment_method CHECK (paymentmethod IN ('QRPH', 'Debit/Credit Card', 'Cash-in-Hand')),
    CONSTRAINT chk_payment_status CHECK (paymentstatus IN ('Pending', 'Paid', 'Refunded')),
    -- a Pending payment has no amount/date yet; a Paid or Refunded one must have both
    CONSTRAINT chk_payment_values CHECK (
        (paymentstatus = 'Pending' AND amount IS NULL AND paiddatetime IS NULL AND referenceno IS NULL)
        OR (paymentstatus IN ('Paid', 'Refunded') AND amount > 0 AND paiddatetime IS NOT NULL)),
    -- online payments carry a reference number; cash does not, and cash is never refunded
    CONSTRAINT chk_payment_reference CHECK (
        (paymentmethod = 'Cash-in-Hand' AND referenceno IS NULL AND paymentstatus <> 'Refunded')
        OR (paymentmethod <> 'Cash-in-Hand' AND (paymentstatus = 'Pending' OR referenceno IS NOT NULL))),
    CONSTRAINT fk_payment_preorder FOREIGN KEY (preorderid) REFERENCES preorder (preorderid)
        ON UPDATE RESTRICT ON DELETE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 70001;

-- SAMPLE DATA (snapshot: December 6, 2026). Demo password: first word of the name in lowercase + 123

INSERT INTO category (categoryid, categoryname) VALUES
(1, 'Prepared Foods'),
(2, 'Arts and Crafts'),
(3, 'Packaged Goods'),
(4, 'Flowers and Plants'),
(5, 'Fresh Produce');

INSERT INTO vendor (vendorid, ownername, email, passwordhash, contactno, accountstatus, dateregistered, dateapproved) VALUES
(10001, 'Ernest Hernandez', 'ehernandez172@gmail.com', 'a5fa319cbaa10f7810d12230580a71ca5c91c81a9be7e7a69aef8d97fcedc7f4', '09536828928', 'Verified', '2026-08-20 09:12:41', '2026-08-22 07:34:19'),
(10002, 'Bryan Flores', 'bryanf1@gmail.com', '1e7b4c76a396af32b76ac6d16d27c2ebffc4eaa5bc92043b48fd8e061fd13d55', '09554626197', 'Verified', '2026-08-21 15:40:03', '2026-08-24 09:17:45'),
(10003, 'Caroline Santos', 'santoscarolineg@gmail.com', '57acef3c5f32757d9ea2d29c4cb0ab49b7d362986b1d26d46ee16303bce5b378', '09344211932', 'Verified', '2026-08-23 10:22:57', '2026-08-27 14:05:12'),
(10004, 'Maria Teresa Cruz', 'mtcruz_woven@gmail.com', '626e3c805e77eeb472c42c6be607be2af7ac5c08fd7050f278e0330fe81abf57', '09178234567', 'Verified', '2026-08-25 08:47:30', '2026-08-28 10:15:00'),
(10005, 'Ramon Garcia', 'ramongarciacoffee@gmail.com', '9fbe8ce3752bf075d69c151d2988c9233bedd5158a1ee7c8d108650b46794c8a', '09285551234', 'Verified', '2026-08-29 13:05:18', '2026-09-01 11:30:00'),
(10006, 'Lourdes Bautista', 'lourdesb_delights@gmail.com', 'b14c0ab8b7ed28af8838f5bd01dc788be92b78f4528840e341b7b69795d0ed37', '09456789012', 'Verified', '2026-08-30 17:58:44', '2026-09-02 09:00:00'),
(10007, 'Grace Del Rosario', 'gracedr.silver@gmail.com', 'd53ecaf3fc441a2086dc0cdc26692699dc8e12dd80f329414d605f1cdc4da3df', '09171239876', 'Verified', '2026-09-03 11:14:09', '2026-09-05 13:20:36'),
(10008, 'Rodrigo Navarro', 'rnavarro.berries@gmail.com', '223e781527acd14b15c77fae54091c1c6cfd0e577dab0a8a9d88c551173373cf', '09209876123', 'Verified', '2026-09-08 07:33:25', '2026-09-10 10:45:51'),
(10009, 'Jennifer Tan', 'jentan.knits@gmail.com', '761e6717326ab7004f4c9490b99c3549b4f8d23419c589b069426b038e691d74', '09062345871', 'Verified', '2026-09-10 19:02:16', '2026-09-12 16:00:08'),
(10010, 'Paolo Dizon', 'paolodizon.peanuts@gmail.com', 'a874dd4a286d12831ae2d53f3f17b8418cf27eeb2ca95dc07fc1c5f982129f4b', '09993456120', 'Ongoing Verification', '2026-12-03 15:22:47', NULL),
(10011, 'Lea Mangaoang', 'leamangaoang88@gmail.com', 'b808523f67d3104bee4e2e44f7ba28df43cccde54693c635c26749e9f4854b9c', '09157784521', 'Rejected', '2026-11-20 11:05:33', NULL);

INSERT INTO customer (customerid, fullname, email, passwordhash, contactno, dateregistered) VALUES
(11001, 'Arvin Manalo', 'amanalo76@gmail.com', '800037c69f110e7eefc4239c95f0076e32d05bb00a30a63f5605cb2fa9c82696', '09231454067', '2026-08-28 14:18:18'),
(11002, 'Ella Tuazon', 'ellatuazon11@gmail.com', 'b19df80bb1142ae243cb61f1abf01c03097ed3897b7e36cca14c07232fb57cc2', '09391694162', '2026-08-30 19:34:19'),
(11003, 'Joyce Cabrera', 'cabreraj308@gmail.com', 'b6e923ba62e03d4404c89339000f782ee30bfec86d657149c0e1978cbe608893', '09791048132', '2026-09-01 07:29:13'),
(11004, 'John Mark Aquino', 'jmaquino333@gmail.com', 'b4b597c714a8f49103da4dab0266af0ee0ae4f8575250a84855c3d76941cd422', '09498714220', '2026-09-02 13:32:12'),
(11005, 'Patricia Reyes', 'preyes99@gmail.com', 'd99bfc50d802e8cda0b95cc21286cbede4be2bc10f9d66cec66f73cb2301c03d', '09181234568', '2026-09-04 09:12:00'),
(11006, 'Mark Anthony Ramos', 'markramos_ph@gmail.com', '43d9423892ab14c9da8388f7036067fa0a15b5663e563f22d3383cfc933c1690', '09279876543', '2026-09-06 16:45:30'),
(11007, 'Beatrice Gomez', 'bea.gomez@gmail.com', '9f0107112d8a667ef4358e7553c9bfd0733b99f572b0202d032aace504a37ed3', '09351112233', '2026-10-14 11:20:10'),
(11008, 'Angelica Ramos', 'aramos_flower@gmail.com', '7382ea2d70b1c174fa1d1b4cdfaa860440f4df5c8231ae9c451b5f9c4e50579b', '09561112233', '2026-09-19 10:00:00'),
(11009, 'Dominic Reyes', 'dreyes_baguio@gmail.com', '8ad7177c6931dd773a9a12f27d0c407e93172d07c13e52f5172d179ce90888b0', '09564445566', '2026-09-19 11:30:00'),
(11010, 'William Bonifacio', 'wbonifacio216@gmail.com', 'e3d13a22d164db55758b1f0566cd93c63cfb12cb8c79590e585ca6b01396a480', '09821150328', '2026-11-15 18:46:29'),
(11011, 'Carla Villanueva', 'cvillanueva.trips@gmail.com', 'e408145e7fc3f031d5aa3b08710d0eddabf61cb11864822af9b16b92c0c9c576', '09175550123', '2026-10-20 08:15:42'),
(11012, 'Rafael Domingo', 'rafdomingo21@gmail.com', '60f6c3fdd8f2efc9aada81b663a5134f4b338b6fb80ad71ca36d2c35fdffeef8', '09228761234', '2026-10-28 21:03:55'),
(11013, 'Kristine Lopez', 'kristinelopez.ph@gmail.com', '796f71289e035a1df58b697058177d612fa57dc23b8435c9447e0f069623998f', '09451239087', '2026-11-02 12:44:17'),
(11014, 'Jose Miguel Santos', 'jmsantos05@gmail.com', '1cd763f4482ed8c2f58fe7608542b975c0b158c81aae7aaade5d58b0164b4a37', '09193456712', '2026-11-10 06:58:08'),
(11015, 'Andrea Lim', 'andrealim.travels@gmail.com', '7188308a4df48f02579edf12a718a61a02f16363b2e8f06e195e44cafb30ce77', '09062221144', '2026-11-22 17:26:31'),
(11016, 'Nathaniel Cruz', 'nathcruz.dev@gmail.com', '3db6a8ebc99a3aecd07f15a82fbb1ee8ffd25fce1de9b2e5fef3c00e11f2360a', '09778883210', '2026-12-05 20:11:46');

INSERT INTO stall (stallid, stallname, stalladdress, opentime, closetime, isactive, vendorid) VALUES
(201, 'Ernesto\'s Bakery', '54 Session Road, Baguio City, 2600 Benguet', '09:00:00', '20:00:00', 1, 10001),
(202, 'Flores Flower Shop', 'Block 3, Hilltop Area, Baguio Public Market, Baguio City, 2600 Benguet', '07:00:00', '19:00:00', 1, 10002),
(203, 'Flores Farm Stand', 'Km. 6 Strawberry Farm, Betag, La Trinidad, 2601 Benguet', '07:00:00', '17:00:00', 1, 10002),
(204, 'Caroline\'s Souvenirs', 'Pasalubong Section, Magsaysay Avenue, Baguio City, 2600 Benguet', '09:00:00', '21:00:00', 1, 10003),
(205, 'Cordillera Handwoven Crafts', 'Upper Session Road, Baguio City, 2600 Benguet', '08:00:00', '19:00:00', 1, 10004),
(206, 'Highland Brew Coffee Shop', 'Mines View Park, Baguio City, 2600 Benguet', '06:00:00', '20:00:00', 1, 10005),
(207, 'Lourdes Ube & Sweets', 'Pasalubong Center, Harrison Road, Baguio City, 2600 Benguet', '08:00:00', '21:00:00', 1, 10006),
(208, 'Baguio Silver Crafts', 'Lower Mines View Park Road, Baguio City, 2600 Benguet', '08:00:00', '18:00:00', 1, 10007),
(209, 'Fresh Strawberry Haven', 'Km. 5, Halsema Highway, Puguis, La Trinidad, 2601 Benguet', '06:00:00', '18:00:00', 1, 10008),
(210, 'Warm Knitwear Corner', 'Night Market Lane, Harrison Road, Baguio City, 2600 Benguet', '10:00:00', '21:00:00', 0, 10009);

INSERT INTO product (productid, productname, unitprice, isactive, stallid, categoryid) VALUES
(101, 'Strawberry Cheesecake', 299.00, 1, 201, 1),
(102, 'Baguio Strawberry Shortcake Slice', 165.00, 1, 201, 1),
(103, 'Ube Ensaymada Box (6 pcs)', 240.00, 1, 201, 1),
(104, 'Ube Crinkles Pack (12 pcs)', 180.00, 1, 201, 1),
(105, 'Ube Cheese Pandesal (10 pcs)', 150.00, 1, 201, 1),
(106, 'Blue Hyacinth Bouquet', 1750.00, 1, 202, 4),
(107, 'Sunflowers in Woven Basket', 850.00, 1, 202, 4),
(108, 'Pink Rose Bouquet', 1200.00, 1, 202, 4),
(109, 'White Stargazer Lily Bouquet', 1350.00, 1, 202, 4),
(110, 'Dried Everlasting Flower Wreath', 450.00, 1, 202, 2),
(111, 'Potted Mini Succulent Set (3 pcs)', 300.00, 1, 202, 4),
(112, 'Fresh Strawberries (500g)', 250.00, 1, 203, 5),
(113, 'Fresh Strawberries (1 kg)', 450.00, 1, 203, 5),
(114, 'Potted Strawberry Plant', 180.00, 1, 203, 4),
(115, 'Everlasting Flower Bundle', 120.00, 1, 203, 4),
(116, 'I Love Baguio Keychain', 50.00, 1, 204, 2),
(117, 'Carved Wooden Barrel Man Figurine', 280.00, 1, 204, 2),
(118, 'Ifugao Bulul Mini Wood Carving', 420.00, 1, 204, 2),
(119, 'Baguio Ref Magnet Set (5 pcs)', 120.00, 1, 204, 2),
(120, 'Pine Cone Christmas Ornament', 90.00, 1, 204, 2),
(121, 'Inabel Handwoven Table Runner', 850.00, 1, 205, 2),
(122, 'Kalinga Handwoven Tote Bag', 650.00, 1, 205, 2),
(123, 'Sagada Woven Coin Purse', 120.00, 1, 205, 2),
(124, 'Ifugao Woven Shawl', 1100.00, 1, 205, 2),
(125, 'Woven Rattan Coaster Set (4 pcs)', 180.00, 0, 205, 2),
(126, 'Benguet Arabica Coffee Beans (250g)', 350.00, 1, 206, 3),
(127, 'Sagada Dark Roast Ground Coffee (250g)', 380.00, 1, 206, 3),
(128, 'Atok Single-Origin Drip Coffee Box (10s)', 320.00, 1, 206, 3),
(129, 'Cordillera Coffee Sampler Box (3 x 100g)', 480.00, 1, 206, 3),
(130, 'Good Shepherd Ube Jam (400g)', 250.00, 1, 207, 3),
(131, 'La Trinidad Strawberry Preserves (350g)', 220.00, 1, 207, 3),
(132, 'Choco-Flakes Peanut Brittle Jar (300g)', 195.00, 0, 207, 3),
(133, 'Peanut Brittle Pack (250g)', 150.00, 1, 207, 3),
(134, 'Ube Halaya Tub (500g)', 280.00, 1, 207, 3),
(135, 'Handcrafted Silver Filigree Ring', 950.00, 1, 208, 2),
(136, 'Silver Filigree Earrings', 1250.00, 1, 208, 2),
(137, 'Silver Pine Tree Pendant', 780.00, 1, 208, 2),
(138, 'Fresh Strawberries (1 kg)', 420.00, 1, 209, 5),
(139, 'Strawberry Wine (750ml)', 380.00, 1, 209, 3),
(140, 'Strawberry Taho Cup', 60.00, 1, 209, 1),
(141, 'Strawberry Jam (350g)', 200.00, 1, 209, 3),
(142, 'Knitted Bonnet and Scarf Set', 380.00, 0, 210, 2),
(143, 'Knitted Wool Mittens', 220.00, 0, 210, 2),
(144, 'Hand-knit Wool Sweater', 950.00, 0, 210, 2);

INSERT INTO preorder (preorderid, preorderdatetime, pickupdatetime, orderstatus, pickedupdatetime, cancelledby, customerid, stallid) VALUES
(50001, '2026-09-05 00:00:44', '2026-09-12 09:30:00', 'Completed', '2026-09-12 10:27:11', NULL, 11001, 206),
(50002, '2026-09-08 13:51:41', '2026-09-11 09:30:00', 'Completed', '2026-09-11 09:22:16', NULL, 11005, 201),
(50003, '2026-09-09 12:46:15', '2026-09-14 13:30:00', 'Completed', '2026-09-14 14:49:25', NULL, 11001, 201),
(50004, '2026-09-09 23:54:04', '2026-09-11 12:00:00', 'Completed', '2026-09-11 12:33:42', NULL, 11002, 208),
(50005, '2026-09-11 09:49:47', '2026-09-15 10:30:00', 'Cancelled', NULL, 'Customer', 11002, 204),
(50006, '2026-09-11 16:38:57', '2026-09-15 19:00:00', 'Completed', '2026-09-15 19:50:10', NULL, 11006, 206),
(50007, '2026-09-11 17:00:11', '2026-09-20 14:30:00', 'Completed', '2026-09-20 15:46:29', NULL, 11002, 207),
(50008, '2026-09-12 00:10:41', '2026-09-13 14:00:00', 'Completed', '2026-09-13 14:41:15', NULL, 11003, 206),
(50009, '2026-09-13 08:31:42', '2026-09-16 11:30:00', 'Cancelled', NULL, 'Customer', 11005, 203),
(50010, '2026-09-14 22:30:02', '2026-09-18 13:30:00', 'Completed', '2026-09-18 14:01:49', NULL, 11001, 207),
(50011, '2026-09-18 18:31:12', '2026-09-19 10:00:00', 'Cancelled', NULL, 'Customer', 11001, 208),
(50012, '2026-09-20 13:43:17', '2026-09-23 08:30:00', 'Completed', '2026-09-23 08:20:48', NULL, 11001, 202),
(50013, '2026-09-20 16:45:31', '2026-09-29 14:00:00', 'Completed', '2026-09-29 14:17:26', NULL, 11005, 201),
(50014, '2026-09-21 12:34:27', '2026-09-21 18:00:00', 'Completed', '2026-09-21 18:02:05', NULL, 11002, 202),
(50015, '2026-09-22 02:40:57', '2026-10-01 10:00:00', 'Completed', '2026-10-01 10:12:13', NULL, 11008, 208),
(50016, '2026-09-25 18:15:27', '2026-10-04 08:30:00', 'Completed', '2026-10-04 08:24:19', NULL, 11003, 209),
(50017, '2026-09-26 16:24:05', '2026-09-27 12:30:00', 'Cancelled', NULL, 'Vendor', 11001, 210),
(50018, '2026-09-27 11:16:55', '2026-10-01 17:00:00', 'Completed', '2026-10-01 17:09:04', NULL, 11003, 202),
(50019, '2026-09-27 23:34:41', '2026-10-02 12:00:00', 'Completed', '2026-10-02 12:05:27', NULL, 11004, 208),
(50020, '2026-09-28 13:00:49', '2026-10-01 18:30:00', 'Cancelled', NULL, 'Customer', 11001, 206),
(50021, '2026-09-29 08:25:21', '2026-10-06 15:30:00', 'Completed', '2026-10-06 15:22:33', NULL, 11006, 209),
(50022, '2026-09-30 11:53:43', '2026-10-06 15:00:00', 'Completed', '2026-10-06 16:04:36', NULL, 11001, 206),
(50023, '2026-10-01 07:59:51', '2026-10-06 18:30:00', 'Completed', '2026-10-06 19:24:10', NULL, 11002, 201),
(50024, '2026-10-03 05:19:32', '2026-10-05 12:00:00', 'Completed', '2026-10-05 12:56:44', NULL, 11006, 210),
(50025, '2026-10-05 15:21:47', '2026-10-09 12:30:00', 'Completed', '2026-10-09 13:58:48', NULL, 11001, 205),
(50026, '2026-10-06 23:32:11', '2026-10-12 16:30:00', 'Cancelled', NULL, 'Customer', 11002, 207),
(50027, '2026-10-07 00:00:50', '2026-10-08 19:00:00', 'Completed', '2026-10-08 18:41:06', NULL, 11001, 210),
(50028, '2026-10-07 00:01:16', '2026-10-09 15:00:00', 'Completed', '2026-10-09 16:06:29', NULL, 11002, 201),
(50029, '2026-10-11 12:58:29', '2026-10-16 18:30:00', 'Completed', '2026-10-16 19:25:46', NULL, 11001, 204),
(50030, '2026-10-11 19:21:34', '2026-10-20 09:00:00', 'Completed', '2026-10-20 09:03:48', NULL, 11001, 207),
(50031, '2026-10-13 13:28:26', '2026-10-17 15:00:00', 'Completed', '2026-10-17 15:22:19', NULL, 11006, 202),
(50032, '2026-10-18 21:46:29', '2026-10-23 12:00:00', 'Completed', '2026-10-23 13:07:02', NULL, 11004, 207),
(50033, '2026-10-18 22:15:23', '2026-10-24 15:00:00', 'Completed', '2026-10-24 16:18:20', NULL, 11004, 201),
(50034, '2026-10-21 09:40:15', '2026-10-26 11:00:00', 'Completed', '2026-10-26 12:28:45', NULL, 11002, 201),
(50035, '2026-10-23 23:43:54', '2026-10-24 16:00:00', 'Completed', '2026-10-24 15:44:29', NULL, 11009, 204),
(50036, '2026-10-24 11:39:25', '2026-11-02 17:00:00', 'Completed', '2026-11-02 17:03:36', NULL, 11001, 209),
(50037, '2026-10-24 21:32:31', '2026-10-31 14:00:00', 'Completed', '2026-10-31 15:12:02', NULL, 11003, 204),
(50038, '2026-10-26 15:52:58', '2026-11-03 17:00:00', 'Cancelled', NULL, 'Customer', 11001, 207),
(50039, '2026-10-26 19:49:12', '2026-11-01 17:30:00', 'Completed', '2026-11-01 18:56:48', NULL, 11001, 202),
(50040, '2026-10-28 19:39:29', '2026-11-02 08:30:00', 'Completed', '2026-11-02 09:35:48', NULL, 11004, 206),
(50041, '2026-10-29 12:01:23', '2026-11-02 10:00:00', 'Completed', '2026-11-02 10:17:18', NULL, 11012, 209),
(50042, '2026-10-29 20:26:20', '2026-11-03 16:30:00', 'Completed', '2026-11-03 17:07:40', NULL, 11003, 207),
(50043, '2026-10-30 01:53:28', '2026-11-08 17:00:00', 'Completed', '2026-11-08 17:24:24', NULL, 11004, 210),
(50044, '2026-10-30 03:00:59', '2026-11-06 10:30:00', 'Cancelled', NULL, 'Customer', 11003, 208),
(50045, '2026-10-30 13:25:03', '2026-11-06 10:30:00', 'Completed', '2026-11-06 10:34:41', NULL, 11003, 201),
(50046, '2026-11-05 17:31:16', '2026-11-14 16:00:00', 'Cancelled', NULL, 'Vendor', 11002, 208),
(50047, '2026-11-07 04:01:31', '2026-11-13 17:00:00', 'Completed', '2026-11-13 18:30:08', NULL, 11004, 210),
(50048, '2026-11-09 01:47:27', '2026-11-17 09:00:00', 'Completed', '2026-11-17 09:09:54', NULL, 11013, 205),
(50049, '2026-11-10 00:47:04', '2026-11-12 16:00:00', 'Completed', '2026-11-12 15:46:16', NULL, 11012, 202),
(50050, '2026-11-10 09:21:39', '2026-11-15 14:00:00', 'Completed', '2026-11-15 14:55:08', NULL, 11001, 206),
(50051, '2026-11-11 07:34:16', '2026-11-17 13:30:00', 'Completed', '2026-11-17 14:06:56', NULL, 11003, 205),
(50052, '2026-11-11 19:49:36', '2026-11-17 07:00:00', 'Completed', '2026-11-17 06:49:33', NULL, 11001, 209),
(50053, '2026-11-12 22:51:43', '2026-11-14 11:30:00', 'Completed', '2026-11-14 12:39:20', NULL, 11001, 209),
(50054, '2026-11-13 23:02:56', '2026-11-19 09:00:00', 'Completed', '2026-11-19 10:30:46', NULL, 11004, 209),
(50055, '2026-11-16 22:07:09', '2026-11-21 13:30:00', 'Completed', '2026-11-21 14:37:46', NULL, 11008, 201),
(50056, '2026-11-17 22:54:59', '2026-11-25 16:00:00', 'Completed', '2026-11-25 16:52:31', NULL, 11005, 205),
(50057, '2026-11-18 14:59:03', '2026-11-25 11:30:00', 'Completed', '2026-11-25 11:40:17', NULL, 11013, 208),
(50058, '2026-11-20 09:39:48', '2026-11-22 06:30:00', 'Cancelled', NULL, 'Vendor', 11004, 206),
(50059, '2026-11-22 12:35:06', '2026-11-27 11:30:00', 'Completed', '2026-11-27 12:07:22', NULL, 11004, 202),
(50060, '2026-11-22 18:12:40', '2026-11-26 17:30:00', 'Completed', '2026-11-26 17:48:04', NULL, 11005, 201),
(50061, '2026-11-22 21:38:16', '2026-11-23 08:00:00', 'Completed', '2026-11-23 08:20:47', NULL, 11015, 206),
(50062, '2026-11-23 14:36:32', '2026-12-02 12:30:00', 'Completed', '2026-12-02 12:47:04', NULL, 11014, 204),
(50063, '2026-11-25 02:06:25', '2026-12-19 16:00:00', 'Cancelled', NULL, 'Customer', 11012, 209),
(50064, '2026-11-25 05:16:44', '2026-11-26 13:30:00', 'Completed', '2026-11-26 14:51:09', NULL, 11005, 205),
(50065, '2026-11-25 14:56:11', '2026-12-18 17:00:00', 'In Progress', NULL, NULL, 11003, 206),
(50066, '2026-11-25 16:51:30', '2026-12-18 09:30:00', 'Ready for Pickup', NULL, NULL, 11006, 205),
(50067, '2026-11-25 17:44:57', '2026-11-28 11:30:00', 'Completed', '2026-11-28 11:38:51', NULL, 11011, 207),
(50068, '2026-11-26 13:05:09', '2026-12-22 09:30:00', 'In Progress', NULL, NULL, 11001, 204),
(50069, '2026-11-26 14:07:10', '2026-11-26 17:30:00', 'Completed', '2026-11-26 17:25:22', NULL, 11003, 201),
(50070, '2026-11-26 20:12:05', '2026-12-24 19:30:00', 'In Progress', NULL, NULL, 11011, 204),
(50071, '2026-11-27 04:13:05', '2026-12-26 12:30:00', 'In Progress', NULL, NULL, 11013, 206),
(50072, '2026-11-27 04:35:00', '2026-11-28 16:30:00', 'Completed', '2026-11-28 17:14:25', NULL, 11003, 204),
(50073, '2026-11-27 09:02:31', '2026-12-02 10:30:00', 'Completed', '2026-12-02 11:33:39', NULL, 11001, 207),
(50074, '2026-11-27 12:12:40', '2026-12-15 18:00:00', 'In Progress', NULL, NULL, 11015, 201),
(50075, '2026-11-27 13:56:12', '2026-12-01 17:00:00', 'Completed', '2026-12-01 17:05:23', NULL, 11002, 202),
(50076, '2026-11-27 14:30:57', '2026-12-21 18:30:00', 'In Progress', NULL, NULL, 11004, 206),
(50077, '2026-11-29 10:36:35', '2026-12-16 14:30:00', 'In Progress', NULL, NULL, 11002, 203),
(50078, '2026-11-29 20:28:57', '2026-12-20 09:30:00', 'In Progress', NULL, NULL, 11005, 202),
(50079, '2026-12-01 13:11:40', '2026-12-19 14:00:00', 'In Progress', NULL, NULL, 11002, 201),
(50080, '2026-12-01 22:26:20', '2026-12-26 20:00:00', 'Cancelled', NULL, 'Customer', 11004, 207),
(50081, '2026-12-02 22:30:41', '2026-12-26 10:30:00', 'In Progress', NULL, NULL, 11006, 204),
(50082, '2026-12-03 21:37:18', '2026-12-15 15:30:00', 'In Progress', NULL, NULL, 11005, 203),
(50083, '2026-12-04 15:45:27', '2026-12-22 15:30:00', 'In Progress', NULL, NULL, 11014, 206),
(50084, '2026-12-05 19:46:46', '2026-12-24 09:00:00', 'In Progress', NULL, NULL, 11012, 206),
(50085, '2026-12-06 06:20:54', '2026-12-24 12:30:00', 'Ready for Pickup', NULL, NULL, 11014, 205),
(50086, '2026-12-06 08:30:24', '2026-12-27 14:30:00', 'In Progress', NULL, NULL, 11014, 202);

INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) VALUES
(50001, 129, 480.00, 2),
(50002, 104, 180.00, 2),
(50002, 105, 150.00, 3),
(50003, 103, 240.00, 3),
(50003, 104, 180.00, 1),
(50003, 102, 165.00, 1),
(50004, 137, 780.00, 2),
(50005, 120, 90.00, 3),
(50005, 118, 420.00, 1),
(50005, 119, 120.00, 2),
(50006, 126, 330.00, 3),
(50006, 127, 380.00, 1),
(50006, 129, 480.00, 2),
(50007, 133, 150.00, 2),
(50007, 134, 280.00, 2),
(50007, 131, 220.00, 2),
(50008, 128, 320.00, 1),
(50009, 114, 180.00, 2),
(50010, 133, 150.00, 2),
(50011, 135, 950.00, 2),
(50012, 110, 450.00, 2),
(50013, 103, 240.00, 4),
(50014, 106, 1750.00, 1),
(50014, 107, 850.00, 1),
(50015, 136, 1250.00, 1),
(50016, 138, 420.00, 1),
(50016, 141, 200.00, 2),
(50017, 143, 220.00, 2),
(50017, 142, 380.00, 1),
(50018, 109, 1350.00, 1),
(50018, 108, 1200.00, 1),
(50018, 107, 850.00, 2),
(50019, 135, 950.00, 1),
(50019, 136, 1250.00, 1),
(50020, 126, 330.00, 1),
(50020, 129, 480.00, 4),
(50021, 139, 380.00, 3),
(50022, 128, 320.00, 1),
(50023, 105, 150.00, 2),
(50024, 144, 950.00, 2),
(50025, 124, 1100.00, 1),
(50025, 122, 650.00, 1),
(50026, 134, 280.00, 3),
(50026, 131, 220.00, 2),
(50026, 132, 195.00, 1),
(50027, 142, 380.00, 1),
(50027, 143, 220.00, 1),
(50027, 144, 950.00, 1),
(50028, 101, 279.00, 2),
(50029, 117, 280.00, 1),
(50030, 130, 250.00, 1),
(50031, 109, 1350.00, 1),
(50032, 134, 280.00, 3),
(50032, 132, 195.00, 3),
(50032, 131, 220.00, 3),
(50032, 133, 150.00, 2),
(50033, 104, 180.00, 3),
(50034, 104, 180.00, 2),
(50035, 116, 50.00, 3),
(50036, 138, 420.00, 1),
(50037, 120, 90.00, 2),
(50038, 130, 250.00, 1),
(50038, 133, 150.00, 1),
(50038, 131, 220.00, 1),
(50038, 132, 195.00, 3),
(50039, 110, 450.00, 1),
(50039, 106, 1750.00, 1),
(50040, 126, 330.00, 1),
(50040, 129, 480.00, 4),
(50041, 139, 380.00, 3),
(50041, 138, 420.00, 1),
(50041, 141, 200.00, 2),
(50041, 140, 60.00, 10),
(50042, 132, 195.00, 1),
(50042, 130, 250.00, 3),
(50042, 131, 220.00, 1),
(50042, 134, 280.00, 2),
(50043, 143, 220.00, 1),
(50044, 135, 950.00, 2),
(50045, 104, 180.00, 1),
(50046, 136, 1250.00, 1),
(50047, 144, 950.00, 2),
(50047, 142, 380.00, 1),
(50047, 143, 220.00, 1),
(50048, 123, 120.00, 2),
(50048, 122, 650.00, 1),
(50049, 111, 300.00, 1),
(50049, 107, 850.00, 1),
(50050, 128, 320.00, 4),
(50051, 124, 1100.00, 1),
(50051, 121, 850.00, 1),
(50052, 139, 380.00, 3),
(50053, 140, 60.00, 12),
(50053, 141, 200.00, 4),
(50053, 138, 420.00, 1),
(50054, 138, 420.00, 1),
(50054, 141, 200.00, 2),
(50054, 139, 380.00, 2),
(50055, 105, 150.00, 2),
(50055, 103, 240.00, 2),
(50056, 123, 120.00, 1),
(50056, 121, 850.00, 1),
(50056, 122, 650.00, 2),
(50057, 136, 1250.00, 1),
(50058, 129, 480.00, 2),
(50059, 108, 1200.00, 1),
(50059, 111, 300.00, 1),
(50059, 109, 1350.00, 1),
(50060, 102, 165.00, 3),
(50060, 103, 240.00, 3),
(50061, 127, 380.00, 2),
(50062, 116, 50.00, 2),
(50062, 119, 120.00, 2),
(50063, 140, 60.00, 6),
(50063, 139, 380.00, 2),
(50064, 122, 650.00, 2),
(50065, 126, 350.00, 1),
(50066, 123, 120.00, 3),
(50066, 122, 650.00, 1),
(50066, 124, 1100.00, 1),
(50067, 131, 220.00, 1),
(50067, 130, 250.00, 1),
(50068, 120, 90.00, 4),
(50068, 118, 420.00, 4),
(50069, 101, 299.00, 3),
(50070, 120, 90.00, 4),
(50071, 126, 350.00, 1),
(50071, 127, 380.00, 1),
(50072, 118, 420.00, 4),
(50072, 116, 50.00, 12),
(50073, 134, 280.00, 1),
(50074, 104, 180.00, 2),
(50074, 101, 299.00, 1),
(50075, 106, 1750.00, 1),
(50076, 128, 320.00, 1),
(50076, 129, 480.00, 2),
(50076, 127, 380.00, 4),
(50076, 126, 350.00, 2),
(50077, 114, 180.00, 2),
(50077, 115, 120.00, 2),
(50078, 110, 450.00, 1),
(50079, 101, 299.00, 1),
(50080, 131, 220.00, 3),
(50080, 133, 150.00, 1),
(50081, 120, 90.00, 2),
(50081, 118, 420.00, 1),
(50082, 112, 250.00, 2),
(50083, 127, 380.00, 2),
(50083, 126, 350.00, 1),
(50084, 127, 380.00, 1),
(50085, 122, 650.00, 1),
(50085, 121, 850.00, 1),
(50085, 123, 120.00, 1),
(50086, 109, 1350.00, 1);

INSERT INTO payment (paymentid, preorderid, paymentmethod, paymentstatus, amount, referenceno, paiddatetime) VALUES
(70001, 50001, 'QRPH', 'Paid', 960.00, 'QR-260905-391634', '2026-09-05 04:42:20'),
(70002, 50002, 'Debit/Credit Card', 'Paid', 810.00, 'CC-260908-9898', '2026-09-08 19:42:57'),
(70003, 50003, 'Debit/Credit Card', 'Paid', 1065.00, 'CC-260909-4912', '2026-09-09 18:18:26'),
(70004, 50004, 'QRPH', 'Paid', 1560.00, 'QR-260910-523907', '2026-09-10 05:24:29'),
(70006, 50006, 'Cash-in-Hand', 'Paid', 2330.00, NULL, '2026-09-15 19:50:10'),
(70007, 50007, 'QRPH', 'Paid', 1300.00, 'QR-260911-789456', '2026-09-11 21:54:09'),
(70008, 50008, 'Cash-in-Hand', 'Paid', 320.00, NULL, '2026-09-13 14:41:15'),
(70010, 50010, 'QRPH', 'Paid', 300.00, 'QR-260915-376764', '2026-09-15 01:16:22'),
(70012, 50012, 'Cash-in-Hand', 'Paid', 900.00, NULL, '2026-09-23 08:20:48'),
(70013, 50013, 'Debit/Credit Card', 'Paid', 960.00, 'CC-260920-3079', '2026-09-20 20:57:07'),
(70014, 50014, 'Cash-in-Hand', 'Paid', 2600.00, NULL, '2026-09-21 18:02:05'),
(70015, 50015, 'Debit/Credit Card', 'Paid', 1250.00, 'CC-260922-8182', '2026-09-22 04:32:55'),
(70016, 50016, 'QRPH', 'Paid', 820.00, 'QR-260925-102702', '2026-09-25 19:52:14'),
(70018, 50018, 'QRPH', 'Paid', 4250.00, 'QR-260927-343720', '2026-09-27 15:56:14'),
(70019, 50019, 'QRPH', 'Paid', 2200.00, 'QR-260928-588821', '2026-09-28 03:49:26'),
(70020, 50020, 'QRPH', 'Refunded', 2250.00, 'QR-260928-413734', '2026-09-28 17:10:36'),
(70021, 50021, 'Cash-in-Hand', 'Paid', 1140.00, NULL, '2026-10-06 15:22:33'),
(70022, 50022, 'QRPH', 'Paid', 320.00, 'QR-260930-051326', '2026-09-30 16:25:33'),
(70023, 50023, 'Cash-in-Hand', 'Paid', 300.00, NULL, '2026-10-06 19:24:10'),
(70024, 50024, 'Cash-in-Hand', 'Paid', 1900.00, NULL, '2026-10-05 12:56:44'),
(70025, 50025, 'QRPH', 'Paid', 1750.00, 'QR-261005-059595', '2026-10-05 18:38:35'),
(70026, 50026, 'QRPH', 'Refunded', 1475.00, 'QR-261007-234863', '2026-10-07 02:22:47'),
(70027, 50027, 'Debit/Credit Card', 'Paid', 1550.00, 'CC-261007-7649', '2026-10-07 02:28:19'),
(70028, 50028, 'Cash-in-Hand', 'Paid', 558.00, NULL, '2026-10-09 16:06:29'),
(70029, 50029, 'QRPH', 'Paid', 280.00, 'QR-261011-055408', '2026-10-11 16:51:17'),
(70030, 50030, 'Debit/Credit Card', 'Paid', 250.00, 'CC-261011-5814', '2026-10-11 21:53:18'),
(70031, 50031, 'Cash-in-Hand', 'Paid', 1350.00, NULL, '2026-10-17 15:22:19'),
(70032, 50032, 'Cash-in-Hand', 'Paid', 2385.00, NULL, '2026-10-23 13:07:02'),
(70033, 50033, 'QRPH', 'Paid', 540.00, 'QR-261019-557306', '2026-10-19 03:12:00'),
(70034, 50034, 'Cash-in-Hand', 'Paid', 360.00, NULL, '2026-10-26 12:28:45'),
(70035, 50035, 'QRPH', 'Paid', 150.00, 'QR-261024-927351', '2026-10-24 02:00:01'),
(70036, 50036, 'QRPH', 'Paid', 420.00, 'QR-261024-577438', '2026-10-24 13:13:59'),
(70037, 50037, 'Debit/Credit Card', 'Paid', 180.00, 'CC-261024-9885', '2026-10-24 23:56:10'),
(70038, 50038, 'QRPH', 'Refunded', 1205.00, 'QR-261026-416680', '2026-10-26 19:54:24'),
(70039, 50039, 'QRPH', 'Paid', 2200.00, 'QR-261026-355137', '2026-10-26 21:21:01'),
(70040, 50040, 'QRPH', 'Paid', 2250.00, 'QR-261029-964066', '2026-10-29 00:43:49'),
(70041, 50041, 'Cash-in-Hand', 'Paid', 2560.00, NULL, '2026-11-02 10:17:18'),
(70042, 50042, 'Debit/Credit Card', 'Paid', 1725.00, 'CC-261030-2745', '2026-10-30 00:28:12'),
(70043, 50043, 'QRPH', 'Paid', 220.00, 'QR-261030-602071', '2026-10-30 07:15:43'),
(70044, 50044, 'QRPH', 'Refunded', 1900.00, 'QR-261030-710526', '2026-10-30 03:32:15'),
(70045, 50045, 'Debit/Credit Card', 'Paid', 180.00, 'CC-261030-7290', '2026-10-30 15:44:55'),
(70047, 50047, 'Cash-in-Hand', 'Paid', 2500.00, NULL, '2026-11-13 18:30:08'),
(70048, 50048, 'Debit/Credit Card', 'Paid', 890.00, 'CC-261109-3451', '2026-11-09 02:37:47'),
(70049, 50049, 'QRPH', 'Paid', 1150.00, 'QR-261110-477327', '2026-11-10 01:40:02'),
(70050, 50050, 'Cash-in-Hand', 'Paid', 1280.00, NULL, '2026-11-15 14:55:08'),
(70051, 50051, 'Cash-in-Hand', 'Paid', 1950.00, NULL, '2026-11-17 14:06:56'),
(70052, 50052, 'Cash-in-Hand', 'Paid', 1140.00, NULL, '2026-11-17 06:49:33'),
(70053, 50053, 'QRPH', 'Paid', 1940.00, 'QR-261113-864141', '2026-11-13 04:18:09'),
(70054, 50054, 'Debit/Credit Card', 'Paid', 1580.00, 'CC-261113-5656', '2026-11-13 23:56:34'),
(70055, 50055, 'Cash-in-Hand', 'Paid', 780.00, NULL, '2026-11-21 14:37:46'),
(70056, 50056, 'Debit/Credit Card', 'Paid', 2270.00, 'CC-261118-2928', '2026-11-18 04:15:07'),
(70057, 50057, 'QRPH', 'Paid', 1250.00, 'QR-261118-387199', '2026-11-18 16:41:03'),
(70058, 50058, 'QRPH', 'Refunded', 960.00, 'QR-261120-441701', '2026-11-20 15:09:09'),
(70059, 50059, 'Debit/Credit Card', 'Paid', 2850.00, 'CC-261122-9505', '2026-11-22 15:27:02'),
(70060, 50060, 'Debit/Credit Card', 'Paid', 1215.00, 'CC-261122-9008', '2026-11-22 22:03:35'),
(70061, 50061, 'QRPH', 'Paid', 760.00, 'QR-261122-171961', '2026-11-22 23:41:13'),
(70062, 50062, 'Debit/Credit Card', 'Paid', 340.00, 'CC-261123-8519', '2026-11-23 20:11:53'),
(70063, 50063, 'Debit/Credit Card', 'Refunded', 1120.00, 'CC-261125-1116', '2026-11-25 03:41:15'),
(70064, 50064, 'Cash-in-Hand', 'Paid', 1300.00, NULL, '2026-11-26 14:51:09'),
(70065, 50065, 'QRPH', 'Paid', 350.00, 'QR-261125-462853', '2026-11-25 16:49:17'),
(70066, 50066, 'Debit/Credit Card', 'Paid', 2110.00, 'CC-261125-2946', '2026-11-25 19:52:06'),
(70067, 50067, 'Debit/Credit Card', 'Paid', 470.00, 'CC-261125-1338', '2026-11-25 22:47:59'),
(70068, 50068, 'Debit/Credit Card', 'Paid', 2040.00, 'CC-261126-5304', '2026-11-26 18:04:44'),
(70069, 50069, 'Cash-in-Hand', 'Paid', 897.00, NULL, '2026-11-26 17:25:22'),
(70070, 50070, 'Cash-in-Hand', 'Pending', NULL, NULL, NULL),
(70071, 50071, 'QRPH', 'Paid', 730.00, 'QR-261127-967041', '2026-11-27 09:31:00'),
(70072, 50072, 'QRPH', 'Paid', 2280.00, 'QR-261127-973462', '2026-11-27 07:00:15'),
(70073, 50073, 'QRPH', 'Paid', 280.00, 'QR-261127-099140', '2026-11-27 10:33:43'),
(70074, 50074, 'QRPH', 'Paid', 659.00, 'QR-261127-206443', '2026-11-27 12:15:48'),
(70075, 50075, 'Debit/Credit Card', 'Paid', 1750.00, 'CC-261127-6674', '2026-11-27 17:27:09'),
(70076, 50076, 'Cash-in-Hand', 'Pending', NULL, NULL, NULL),
(70077, 50077, 'QRPH', 'Pending', NULL, NULL, NULL),
(70078, 50078, 'Cash-in-Hand', 'Pending', NULL, NULL, NULL),
(70079, 50079, 'Cash-in-Hand', 'Pending', NULL, NULL, NULL),
(70081, 50081, 'Cash-in-Hand', 'Pending', NULL, NULL, NULL),
(70082, 50082, 'QRPH', 'Paid', 500.00, 'QR-261204-267755', '2026-12-04 03:17:00'),
(70083, 50083, 'Cash-in-Hand', 'Pending', NULL, NULL, NULL),
(70084, 50084, 'QRPH', 'Pending', NULL, NULL, NULL),
(70085, 50085, 'QRPH', 'Pending', NULL, NULL, NULL),
(70086, 50086, 'Debit/Credit Card', 'Paid', 1350.00, 'CC-261206-0591', '2026-12-06 11:34:53');

ALTER TABLE preorder AUTO_INCREMENT = 50087;
ALTER TABLE payment AUTO_INCREMENT = 70087;

-- =====================================================================
-- Database objects used by the PA-Salubong app
-- =====================================================================

-- ---------------------------------------------------------------------
-- VIEWS
-- ---------------------------------------------------------------------

-- Products a customer may order: active product, active stall, Verified vendor
CREATE OR REPLACE VIEW vw_catalog AS
SELECT p.productid, p.productname, p.unitprice,
       c.categoryid, c.categoryname,
       s.stallid, s.stallname, s.stalladdress, s.opentime, s.closetime,
       v.vendorid, v.ownername, v.contactno AS vendorcontact
FROM product p
JOIN category c ON c.categoryid = p.categoryid
JOIN stall s    ON s.stallid = p.stallid
JOIN vendor v   ON v.vendorid = s.vendorid
WHERE p.isactive = 1 AND s.isactive = 1 AND v.accountstatus = 'Verified';

-- Line items of an order with product names and subtotals, for detail screens
CREATE OR REPLACE VIEW vw_order_lines AS
SELECT d.preorderid, d.productid, p.productname, c.categoryname,
       d.unitpriceatorder, d.quantity,
       d.unitpriceatorder * d.quantity AS subtotal
FROM preorderdetail d
JOIN product p  ON p.productid = d.productid
JOIN category c ON c.categoryid = p.categoryid;

-- ---------------------------------------------------------------------
-- FUNCTIONS
-- ---------------------------------------------------------------------
DELIMITER //

-- Total amount of an order (sum of quantity x price at order time)
CREATE FUNCTION fn_order_total(p_preorderid INT)
RETURNS DECIMAL(10,2)
READS SQL DATA
BEGIN
    DECLARE v_total DECIMAL(10,2);
    SELECT COALESCE(SUM(unitpriceatorder * quantity), 0) INTO v_total
    FROM preorderdetail WHERE preorderid = p_preorderid;
    RETURN v_total;
END //

-- 1 if a pick-up time is allowed for a stall (BR-07), otherwise 0
CREATE FUNCTION fn_valid_pickup(p_stallid INT, p_ordertime DATETIME, p_pickup DATETIME)
RETURNS TINYINT
READS SQL DATA
BEGIN
    DECLARE v_open TIME;
    DECLARE v_close TIME;
    SELECT opentime, closetime INTO v_open, v_close FROM stall WHERE stallid = p_stallid;
    IF v_open IS NULL THEN RETURN 0; END IF;
    IF p_pickup < p_ordertime + INTERVAL 2 HOUR THEN RETURN 0; END IF;
    IF p_pickup > p_ordertime + INTERVAL 30 DAY THEN RETURN 0; END IF;
    IF TIME(p_pickup) < v_open OR TIME(p_pickup) > v_close THEN RETURN 0; END IF;
    RETURN 1;
END //

DELIMITER ;

-- the summary view uses fn_order_total, so it is (re)created after the function
CREATE OR REPLACE VIEW vw_order_summary AS
SELECT o.preorderid, o.preorderdatetime, o.pickupdatetime, o.orderstatus,
       o.pickedupdatetime, o.cancelledby,
       o.customerid, cu.fullname AS customername, cu.contactno AS customercontact,
       o.stallid, s.stallname, s.vendorid,
       (SELECT COUNT(*) FROM preorderdetail d WHERE d.preorderid = o.preorderid) AS itemcount,
       fn_order_total(o.preorderid) AS ordertotal,
       y.paymentid, y.paymentmethod, y.paymentstatus, y.referenceno, y.paiddatetime
FROM preorder o
JOIN customer cu ON cu.customerid = o.customerid
JOIN stall s     ON s.stallid = o.stallid
LEFT JOIN payment y ON y.preorderid = o.preorderid;

-- ---------------------------------------------------------------------
-- STORED PROCEDURES (errors are raised with SIGNAL so the app can show the message)
-- ---------------------------------------------------------------------
DELIMITER //

-- Customer pays a QRPH / card order online (BR-10)
CREATE PROCEDURE sp_pay_order(IN p_preorderid INT, IN p_customerid INT, IN p_referenceno VARCHAR(30))
BEGIN
    DECLARE v_status VARCHAR(20);
    DECLARE v_pickup DATETIME;
    DECLARE v_method VARCHAR(20);
    DECLARE v_paystatus VARCHAR(10);

    SELECT o.orderstatus, o.pickupdatetime, y.paymentmethod, y.paymentstatus
      INTO v_status, v_pickup, v_method, v_paystatus
    FROM preorder o JOIN payment y ON y.preorderid = o.preorderid
    WHERE o.preorderid = p_preorderid AND o.customerid = p_customerid
    FOR UPDATE;

    IF v_status IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Order not found under your account.';
    ELSEIF v_status NOT IN ('In Progress', 'Ready for Pickup') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Only open orders can be paid.';
    ELSEIF v_paystatus <> 'Pending' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'This order is already paid.';
    ELSEIF v_method = 'Cash-in-Hand' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Cash-in-Hand orders are paid at the stall.';
    ELSEIF NOW() >= v_pickup THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Online payment must be made before the pick-up time.';
    ELSEIF p_referenceno IS NULL OR p_referenceno = '' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'A payment reference number is required.';
    END IF;

    UPDATE payment
       SET paymentstatus = 'Paid', amount = fn_order_total(p_preorderid),
           referenceno = p_referenceno, paiddatetime = NOW()
     WHERE preorderid = p_preorderid;
END //

-- Vendor hands over an order (BR-12); cash is recorded as paid at this moment
CREATE PROCEDURE sp_complete_pickup(IN p_preorderid INT, IN p_vendorid INT)
BEGIN
    DECLARE v_status VARCHAR(20);
    DECLARE v_owner INT;
    DECLARE v_method VARCHAR(20);
    DECLARE v_paystatus VARCHAR(10);

    SELECT o.orderstatus, s.vendorid, y.paymentmethod, y.paymentstatus
      INTO v_status, v_owner, v_method, v_paystatus
    FROM preorder o
    JOIN stall s ON s.stallid = o.stallid
    LEFT JOIN payment y ON y.preorderid = o.preorderid
    WHERE o.preorderid = p_preorderid
    FOR UPDATE;

    IF v_status IS NULL OR v_owner <> p_vendorid THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Order not found in your stalls.';
    ELSEIF v_status NOT IN ('In Progress', 'Ready for Pickup') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Only open orders can be completed.';
    ELSEIF v_method <> 'Cash-in-Hand' AND v_paystatus <> 'Paid' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Online order is not yet paid by the customer.';
    END IF;

    IF v_method = 'Cash-in-Hand' THEN
        UPDATE payment
           SET paymentstatus = 'Paid', amount = fn_order_total(p_preorderid), paiddatetime = NOW()
         WHERE preorderid = p_preorderid;
    END IF;

    UPDATE preorder
       SET orderstatus = 'Completed', pickedupdatetime = NOW()
     WHERE preorderid = p_preorderid;
END //

-- Customer or vendor cancels an open order (BR-11, BR-12)
-- Paid payment -> Refunded; Pending payment record -> deleted
CREATE PROCEDURE sp_cancel_order(IN p_preorderid INT, IN p_cancelledby VARCHAR(10), IN p_actorid INT)
BEGIN
    DECLARE v_status VARCHAR(20);
    DECLARE v_pickup DATETIME;
    DECLARE v_customer INT;
    DECLARE v_owner INT;

    SELECT o.orderstatus, o.pickupdatetime, o.customerid, s.vendorid
      INTO v_status, v_pickup, v_customer, v_owner
    FROM preorder o JOIN stall s ON s.stallid = o.stallid
    WHERE o.preorderid = p_preorderid
    FOR UPDATE;

    IF v_status IS NULL
       OR (p_cancelledby = 'Customer' AND v_customer <> p_actorid)
       OR (p_cancelledby = 'Vendor' AND v_owner <> p_actorid)
       OR p_cancelledby NOT IN ('Customer', 'Vendor') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Order not found under your account.';
    ELSEIF p_cancelledby = 'Customer' AND v_status <> 'In Progress' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Only In Progress orders can be cancelled by the customer.';
    ELSEIF p_cancelledby = 'Customer' AND NOW() > v_pickup - INTERVAL 2 HOUR THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Orders can only be cancelled until 2 hours before pick-up.';
    ELSEIF v_status NOT IN ('In Progress', 'Ready for Pickup') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Only open orders can be cancelled.';
    END IF;

    UPDATE payment SET paymentstatus = 'Refunded'
     WHERE preorderid = p_preorderid AND paymentstatus = 'Paid';
    DELETE FROM payment
     WHERE preorderid = p_preorderid AND paymentstatus = 'Pending';
    UPDATE preorder SET orderstatus = 'Cancelled', cancelledby = p_cancelledby
     WHERE preorderid = p_preorderid;
END //

-- Platform owner approves or rejects a vendor application (BR-02); run outside the app
CREATE PROCEDURE sp_verify_vendor(IN p_vendorid INT, IN p_decision VARCHAR(25))
BEGIN
    DECLARE v_status VARCHAR(25);
    SELECT accountstatus INTO v_status FROM vendor WHERE vendorid = p_vendorid FOR UPDATE;

    IF v_status IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Vendor not found.';
    ELSEIF v_status <> 'Ongoing Verification' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Vendor application was already decided.';
    ELSEIF p_decision NOT IN ('Verified', 'Rejected') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Decision must be Verified or Rejected.';
    END IF;

    UPDATE vendor
       SET accountstatus = p_decision,
           dateapproved = IF(p_decision = 'Verified', NOW(), NULL)
     WHERE vendorid = p_vendorid;
END //

-- ---------------------------------------------------------------------
-- TRIGGER: a line item must be an active product from the order's stall (BR-06)
-- ---------------------------------------------------------------------
CREATE TRIGGER trg_detail_same_stall
BEFORE INSERT ON preorderdetail
FOR EACH ROW
BEGIN
    DECLARE v_orderstall INT;
    DECLARE v_productstall INT;
    DECLARE v_active TINYINT;
    SELECT stallid INTO v_orderstall FROM preorder WHERE preorderid = NEW.preorderid;
    SELECT stallid, isactive INTO v_productstall, v_active FROM product WHERE productid = NEW.productid;
    IF v_productstall IS NULL OR v_productstall <> v_orderstall THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'All items in one order must come from the same stall.';
    ELSEIF v_active = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'This product is no longer available.';
    END IF;
END //

DELIMITER ;
