USE [QuanLyCafe];
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;
GO

BEGIN TRANSACTION;
    DELETE FROM dbo.DoanhThu;
    DELETE FROM dbo.ChiTietHoaDon;
    DELETE FROM dbo.HoaDon;
COMMIT TRANSACTION;
GO

IF EXISTS (
    SELECT 1
    FROM sys.identity_columns
    WHERE object_id = OBJECT_ID(N'dbo.ChiTietHoaDon')
)
BEGIN
    DBCC CHECKIDENT ('dbo.ChiTietHoaDon', RESEED, 0);
END
GO

SELECT
    'HoaDon' AS TableName, COUNT(*) AS Cnt
FROM dbo.HoaDon
UNION ALL
SELECT
    'ChiTietHoaDon' AS TableName, COUNT(*) AS Cnt
FROM dbo.ChiTietHoaDon
UNION ALL
SELECT
    'DoanhThu' AS TableName, COUNT(*) AS Cnt
FROM dbo.DoanhThu;
GO
