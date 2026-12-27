INSERT INTO `country` (code, `name`, flag)
SELECT ?, ?, flag FROM `country` LIMIT 1
