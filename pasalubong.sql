-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Nov 16, 2026 at 06:40 AM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `pasalubong`
--

-- --------------------------------------------------------

--
-- Table structure for table `category`
--

CREATE TABLE `category` (
  `categoryid` int(11) NOT NULL,
  `categoryname` varchar(55) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `category`
--

INSERT INTO `category` (`categoryid`, `categoryname`) VALUES
(1, 'Prepared Foods'),
(2, 'Arts and Crafts'),
(3, 'Packaged Goods');

-- --------------------------------------------------------

--
-- Table structure for table `customer`
--

CREATE TABLE `customer` (
  `customerid` int(11) NOT NULL,
  `name` varchar(55) DEFAULT NULL,
  `email` varchar(67) DEFAULT NULL,
  `contactno` varchar(12) NOT NULL,
  `dateresgistered` datetime NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `customer`
--

INSERT INTO `customer` (`customerid`, `name`, `email`, `contactno`, `dateresgistered`) VALUES
(11001, 'Arvin Manalo', 'amanalo76@gmail.com', '09231454067', '2026-09-17 14:18:18'),
(11002, 'Ella Tuazon', 'ellatuazon11@gmail.com', '0939169416', '2026-09-20 19:34:19'),
(11003, 'Joyce Cabrera', 'cabreraj308@gmail.com', '09791048132', '2026-09-29 07:29:13'),
(11004, 'John Mark Aquino', 'jmaquino333@gmail.com', '09498714220', '2026-10-02 13:32:12'),
(11005, 'Patricia Reyes', 'preyes99@gmail.com', '09181234568', '2026-10-05 09:12:00'),
(11006, 'Mark Anthony Ramos', 'markramos_ph@gmail.com', '09279876543', '2026-10-10 16:45:30'),
(11007, 'Beatrice Gomez', 'bea.gomez@gmail.com', '09351112233', '2026-10-14 11:20:10'),
(11008, 'Angelica Ramos', 'aramos_flower@gmail.com', '09561112233', '2026-09-19 10:00:00'),
(11009, 'Dominic Reyes', 'dreyes_baguio@gmail.com', '09564445566', '2026-09-19 11:30:00'),
(11010, 'Billy Bong', 'bbong216@gmail.com', '09821150328', '2026-11-15 18:46:29');

-- --------------------------------------------------------

--
-- Table structure for table `preorder`
--

CREATE TABLE `preorder` (
  `preorderid` int(11) NOT NULL,
  `preorderdatetime` datetime NOT NULL,
  `pickupdatetime` datetime DEFAULT NULL,
  `orderstatus` varchar(55) DEFAULT NULL,
  `paymentmethod` varchar(55) DEFAULT NULL,
  `paymentdate` datetime DEFAULT NULL,
  `customerid` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `preorder`
--

INSERT INTO `preorder` (`preorderid`, `preorderdatetime`, `pickupdatetime`, `orderstatus`, `paymentmethod`, `paymentdate`, `customerid`) VALUES
(9401, '2026-09-01 10:00:00', '2026-09-05 10:00:00', 'Completed', 'QRPH', '2026-09-05 09:30:00', 11001),
(9402, '2026-09-02 10:00:00', '2026-09-06 10:00:00', 'Completed', 'QRPH', '2026-09-06 09:30:00', 11002),
(9403, '2026-09-03 10:00:00', '2026-09-07 10:00:00', 'Completed', 'Cash-in-Hand', '2026-09-07 09:30:00', 11003),
(9404, '2026-09-04 10:00:00', '2026-09-08 10:00:00', 'Completed', 'QRPH', '2026-09-08 09:30:00', 11004),
(9405, '2026-09-05 10:00:00', '2026-09-09 10:00:00', 'Completed', 'Debit/Credit Card', '2026-09-09 09:30:00', 11001),
(9406, '2026-09-06 10:00:00', '2026-09-10 10:00:00', 'Completed', 'QRPH', '2026-09-10 09:30:00', 11005),
(9407, '2026-09-07 10:00:00', '2026-09-11 10:00:00', 'Completed', 'Cash-in-Hand', '2026-09-11 09:30:00', 11006),
(9408, '2026-09-08 10:00:00', '2026-09-12 10:00:00', 'Completed', 'QRPH', '2026-09-12 09:30:00', 11002),
(9409, '2026-09-09 10:00:00', '2026-09-13 10:00:00', 'Completed', 'Cash-in-Hand', '2026-09-13 09:30:00', 11003),
(9410, '2026-09-10 10:00:00', '2026-09-14 10:00:00', 'Completed', 'QRPH', '2026-09-14 09:30:00', 11004),
(9411, '2026-09-11 10:00:00', '2026-09-15 10:00:00', 'Completed', 'Debit/Credit Card', '2026-09-15 09:30:00', 11005),
(9412, '2026-09-12 10:00:00', '2026-09-16 10:00:00', 'Completed', 'QRPH', '2026-09-16 09:30:00', 11006),
(9501, '2026-09-01 10:00:00', '2026-09-05 10:00:00', 'Completed', 'QRPH', '2026-09-05 09:30:00', 11001),
(9502, '2026-09-02 10:00:00', '2026-09-06 10:00:00', 'Completed', 'QRPH', '2026-09-06 09:30:00', 11001),
(9503, '2026-09-03 10:00:00', '2026-09-07 10:00:00', 'Completed', 'Cash-in-Hand', '2026-09-07 09:30:00', 11001),
(9504, '2026-09-04 10:00:00', '2026-09-08 10:00:00', 'Completed', 'QRPH', '2026-09-08 09:30:00', 11001),
(9505, '2026-09-05 10:00:00', '2026-09-09 10:00:00', 'Completed', 'Debit/Credit Card', '2026-09-09 09:30:00', 11002),
(9506, '2026-09-06 10:00:00', '2026-09-10 10:00:00', 'Completed', 'QRPH', '2026-09-10 09:30:00', 11002),
(9507, '2026-09-07 10:00:00', '2026-09-11 10:00:00', 'Completed', 'Cash-in-Hand', '2026-09-11 09:30:00', 11002),
(9508, '2026-09-08 10:00:00', '2026-09-12 10:00:00', 'Completed', 'QRPH', '2026-09-12 09:30:00', 11003),
(9509, '2026-09-09 10:00:00', '2026-09-13 10:00:00', 'Completed', 'Cash-in-Hand', '2026-09-13 09:30:00', 11003),
(9510, '2026-09-10 10:00:00', '2026-09-14 10:00:00', 'Completed', 'QRPH', '2026-09-14 09:30:00', 11003),
(9511, '2026-09-11 10:00:00', '2026-09-15 10:00:00', 'Completed', 'Debit/Credit Card', '2026-09-15 09:30:00', 11004),
(9512, '2026-09-12 10:00:00', '2026-09-16 10:00:00', 'Completed', 'QRPH', '2026-09-16 09:30:00', 11004),
(917260001, '2026-09-17 13:25:46', '2026-09-22 14:25:46', 'Completed', 'Cash-in-Hand', '2026-09-22 13:38:18', 11002),
(918260001, '2026-09-18 12:24:45', '2026-09-21 12:24:45', 'Completed', 'Debit/Credit Card', '2026-09-21 11:12:20', 11001),
(918260002, '2026-09-18 16:35:46', '2026-09-23 16:35:46', 'Completed', 'QRPH', '2026-09-23 15:23:35', 11004),
(920260001, '2026-09-20 12:23:52', '2026-09-24 13:23:52', 'In Progress', NULL, NULL, 11003),
(920260002, '2026-09-20 14:00:00', '2026-09-24 15:00:00', 'In Progress', NULL, NULL, 11008),
(920260003, '2026-09-20 16:30:00', '2026-09-24 17:00:00', 'In Progress', NULL, NULL, 11009),
(921260001, '2026-09-21 10:15:00', '2026-09-25 14:00:00', 'Completed', 'QRPH', '2026-09-25 13:45:00', 11005),
(922260001, '2026-09-22 11:30:00', '2026-09-26 15:00:00', 'Completed', 'Cash-in-Hand', '2026-09-26 14:50:00', 11006),
(931260001, '2026-10-10 09:00:00', '2026-10-14 10:00:00', 'Completed', 'QRPH', '2026-10-14 09:45:00', 11001),
(932260001, '2026-10-12 11:15:00', '2026-10-16 14:00:00', 'Completed', 'Cash-in-Hand', '2026-10-16 13:50:00', 11002),
(933260001, '2026-10-14 14:00:00', '2026-10-18 11:00:00', 'Completed', 'Debit/Credit Card', '2026-10-18 10:30:00', 11004),
(934260001, '2026-10-15 16:30:00', '2026-10-19 15:00:00', 'Completed', 'QRPH', '2026-10-19 14:40:00', 11005),
(934260002, '2026-11-16 13:03:24', '2026-11-26 17:00:00', 'Cancelled', NULL, NULL, 11001),
(934260003, '2026-11-16 13:29:45', '2026-11-28 19:00:00', 'In Progress', NULL, NULL, 11005),
(934260004, '2026-11-16 13:30:20', '2026-11-26 13:45:00', 'In Progress', NULL, NULL, 11009),
(934260005, '2026-11-16 13:31:51', '2026-11-25 14:00:00', 'Cancelled', NULL, NULL, 11003);

-- --------------------------------------------------------

--
-- Table structure for table `preorderdetail`
--

CREATE TABLE `preorderdetail` (
  `preorderid` int(11) NOT NULL,
  `productid` int(11) NOT NULL,
  `unitpriceatorder` decimal(10,2) DEFAULT 0.00,
  `quantity` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `preorderdetail`
--

INSERT INTO `preorderdetail` (`preorderid`, `productid`, `unitpriceatorder`, `quantity`) VALUES
(9401, 101, 299.00, 2),
(9402, 101, 299.00, 1),
(9403, 101, 299.00, 3),
(9404, 101, 299.00, 2),
(9405, 106, 850.00, 1),
(9406, 106, 850.00, 2),
(9407, 106, 850.00, 1),
(9408, 102, 50.00, 10),
(9409, 102, 50.00, 5),
(9410, 102, 50.00, 4),
(9411, 103, 1750.00, 1),
(9412, 103, 1750.00, 1),
(9501, 101, 299.00, 2),
(9502, 102, 50.00, 4),
(9503, 106, 850.00, 1),
(9504, 101, 299.00, 1),
(9505, 103, 1750.00, 1),
(9506, 102, 50.00, 5),
(9507, 101, 299.00, 1),
(9508, 106, 850.00, 2),
(9509, 101, 299.00, 1),
(9510, 102, 50.00, 2),
(9511, 103, 1750.00, 1),
(9512, 101, 299.00, 2),
(917260001, 102, 200.00, 4),
(918260001, 104, 250.00, 2),
(918260002, 101, 498.00, 2),
(920260001, 103, 1450.00, 1),
(920260002, 107, 850.00, 2),
(920260003, 108, 1200.00, 1),
(921260001, 105, 350.00, 3),
(922260001, 106, 850.00, 1),
(931260001, 102, 200.00, 3),
(932260001, 104, 250.00, 2),
(933260001, 106, 850.00, 1),
(934260001, 101, 299.00, 2),
(934260002, 115, 650.00, 3),
(934260003, 116, 120.00, 3),
(934260004, 106, 850.00, 4),
(934260005, 116, 120.00, 1);

-- --------------------------------------------------------

--
-- Table structure for table `product`
--

CREATE TABLE `product` (
  `productid` int(11) NOT NULL,
  `productname` varchar(55) NOT NULL,
  `unitprice` decimal(10,2) DEFAULT 0.00,
  `isactive` tinyint(1) DEFAULT NULL,
  `stallid` int(11) NOT NULL,
  `categoryid` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `product`
--

INSERT INTO `product` (`productid`, `productname`, `unitprice`, `isactive`, `stallid`, `categoryid`) VALUES
(101, 'Strawberry Cheesecake', 299.00, 1, 106001, 1),
(102, 'I Love Baguio Keychain', 50.00, 1, 108001, 2),
(103, 'Blue Hyacinth Bouquet', 1750.00, 1, 107001, 3),
(104, 'Good Shepherd Ube Jam (400g)', 250.00, 1, 111001, 3),
(105, 'Benguet Arabica Coffee Beans (250g)', 350.00, 1, 110001, 3),
(106, 'Inabel Handwoven Table Runner', 850.00, 1, 109001, 2),
(107, 'Sunflowers in Woven Basket', 850.00, 1, 107001, 3),
(108, 'Pink Rose Bouquet', 1200.00, 1, 107001, 3),
(109, 'Baguio Strawberry Shortcake Slice', 165.00, 1, 106001, 1),
(110, 'Ube Ensaymada Box (6 pcs)', 240.00, 1, 106001, 1),
(111, 'Dried Everlasting Flower Wreath', 450.00, 1, 107001, 2),
(112, 'Fresh White Stargazer Lily Bouquet', 1350.00, 1, 107001, 3),
(113, 'Carved Wooden Barrel Man Figurine', 280.00, 1, 108001, 2),
(114, 'Ifugao Bulul Mini Wood Carving', 420.00, 1, 108001, 2),
(115, 'Kalinga Handwoven Tote Bag', 650.00, 1, 109001, 2),
(116, 'Sagada Woven Coin Purse', 120.00, 1, 109001, 2),
(117, 'Sagada Dark Roast Ground Coffee (250g)', 380.00, 1, 110001, 3),
(118, 'Atok Single-Origin Drip Coffee Box (10s)', 320.00, 1, 110001, 3),
(119, 'La Trinidad Strawberry Preserves (350g)', 220.00, 1, 111001, 3),
(120, 'Choco-Flakes Peanut Brittle Jar (300g)', 195.00, 0, 111001, 3);

-- --------------------------------------------------------

--
-- Table structure for table `stall`
--

CREATE TABLE `stall` (
  `stallid` int(11) NOT NULL,
  `stallname` varchar(55) NOT NULL,
  `stalladdress` varchar(255) DEFAULT NULL,
  `operatinghours` varchar(100) NOT NULL,
  `vendorid` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `stall`
--

INSERT INTO `stall` (`stallid`, `stallname`, `stalladdress`, `operatinghours`, `vendorid`) VALUES
(106001, 'Ernesto\'s Bakery', '54 Session Road, Baguio City, 2600 Benguet', '9:00AM - 8:00PM', 10001),
(107001, 'Flores Flower Shop', 'Block 3, Hilltop Area, Baguio Public Market, Baguio City, 2600 Benguet', '7:00AM - 7:00PM', 10002),
(108001, 'Caroline\'s Souvenirs', 'Pasalubong Section, Magsaysay Ave, Baguio City, 2600 Benguet', '9:00AM - 9:00PM', 10003),
(109001, 'Cordillera Handwoven Crafts', 'Upper Session Road, Baguio City, 2600 Benguet', '8:00AM - 7:00PM', 10004),
(110001, 'Highland Brew Coffee Shop', 'Mines View Park, Baguio City, 2600 Benguet', '6:00AM - 8:00PM', 10005),
(111001, 'Lourdes Ube & Sweets', 'Pasalubong Center, Harrison Road, Baguio City, 2600 Benguet', '8:00AM - 9:00PM', 10006);

-- --------------------------------------------------------

--
-- Table structure for table `vendor`
--

CREATE TABLE `vendor` (
  `vendorid` int(11) NOT NULL,
  `ownername` varchar(55) NOT NULL,
  `email` varchar(55) DEFAULT NULL,
  `contactno` varchar(12) DEFAULT NULL,
  `accountstatus` varchar(25) DEFAULT NULL,
  `dateapproved` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `vendor`
--

INSERT INTO `vendor` (`vendorid`, `ownername`, `email`, `contactno`, `accountstatus`, `dateapproved`) VALUES
(10001, 'Ernest Hernandez', 'ehernandez172@gmail.com', '09536828928', 'Verified', '2026-08-22 07:34:19'),
(10002, 'Bryan Flores', 'bryanf1@gmail.com', '09554626197', 'Verified', '2026-08-24 09:17:45'),
(10003, 'Caroline Santos', 'santoscarolineg@gmail.com', '09344211932', 'Ongoing Verification', NULL),
(10004, 'Maria Teresa Cruz', 'mtcruz_woven@gmail.com', '09178234567', 'Verified', '2026-08-28 10:15:00'),
(10005, 'Ramon Garcia', 'ramongarciacoffee@gmail.com', '09285551234', 'Verified', '2026-09-01 11:30:00'),
(10006, 'Lourdes Bautista', 'lourdesb_delights@gmail.com', '09456789012', 'Verified', '2026-09-02 09:00:00');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `category`
--
ALTER TABLE `category`
  ADD PRIMARY KEY (`categoryid`);

--
-- Indexes for table `customer`
--
ALTER TABLE `customer`
  ADD PRIMARY KEY (`customerid`),
  ADD UNIQUE KEY `contactno_UNIQUE` (`contactno`);

--
-- Indexes for table `preorder`
--
ALTER TABLE `preorder`
  ADD PRIMARY KEY (`preorderid`),
  ADD KEY `idx_customerid` (`customerid`);

--
-- Indexes for table `preorderdetail`
--
ALTER TABLE `preorderdetail`
  ADD PRIMARY KEY (`preorderid`,`productid`),
  ADD KEY `idx_productid` (`productid`);

--
-- Indexes for table `product`
--
ALTER TABLE `product`
  ADD PRIMARY KEY (`productid`),
  ADD UNIQUE KEY `productname_UNIQUE` (`productname`),
  ADD KEY `stallid` (`stallid`),
  ADD KEY `categoryid` (`categoryid`);

--
-- Indexes for table `stall`
--
ALTER TABLE `stall`
  ADD PRIMARY KEY (`stallid`),
  ADD UNIQUE KEY `stallname_UNIQUE` (`stallname`),
  ADD KEY `vendorid` (`vendorid`);

--
-- Indexes for table `vendor`
--
ALTER TABLE `vendor`
  ADD PRIMARY KEY (`vendorid`),
  ADD UNIQUE KEY `ownername_UNIQUE` (`ownername`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `category`
--
ALTER TABLE `category`
  MODIFY `categoryid` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT for table `customer`
--
ALTER TABLE `customer`
  MODIFY `customerid` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=11011;

--
-- AUTO_INCREMENT for table `preorder`
--
ALTER TABLE `preorder`
  MODIFY `preorderid` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=934260006;

--
-- AUTO_INCREMENT for table `product`
--
ALTER TABLE `product`
  MODIFY `productid` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=121;

--
-- AUTO_INCREMENT for table `stall`
--
ALTER TABLE `stall`
  MODIFY `stallid` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=111002;

--
-- AUTO_INCREMENT for table `vendor`
--
ALTER TABLE `vendor`
  MODIFY `vendorid` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=10007;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `preorder`
--
ALTER TABLE `preorder`
  ADD CONSTRAINT `preorder_ibfk_1` FOREIGN KEY (`customerid`) REFERENCES `customer` (`customerid`) ON UPDATE CASCADE;

--
-- Constraints for table `preorderdetail`
--
ALTER TABLE `preorderdetail`
  ADD CONSTRAINT `preorderdetail_ibfk_1` FOREIGN KEY (`preorderid`) REFERENCES `preorder` (`preorderid`) ON DELETE CASCADE,
  ADD CONSTRAINT `preorderdetail_ibfk_2` FOREIGN KEY (`productid`) REFERENCES `product` (`productid`) ON UPDATE CASCADE;

--
-- Constraints for table `product`
--
ALTER TABLE `product`
  ADD CONSTRAINT `product_ibfk_1` FOREIGN KEY (`stallid`) REFERENCES `stall` (`stallid`) ON DELETE CASCADE ON UPDATE CASCADE,
  ADD CONSTRAINT `product_ibfk_2` FOREIGN KEY (`categoryid`) REFERENCES `category` (`categoryid`);

--
-- Constraints for table `stall`
--
ALTER TABLE `stall`
  ADD CONSTRAINT `stall_ibfk_1` FOREIGN KEY (`vendorid`) REFERENCES `vendor` (`vendorid`) ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
