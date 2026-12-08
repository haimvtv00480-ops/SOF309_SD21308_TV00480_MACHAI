IF COL_LENGTH('NhanVien', 'IsDeleted') IS NULL
BEGIN
    ALTER TABLE NhanVien
    ADD IsDeleted BIT NOT NULL CONSTRAINT DF_NhanVien_IsDeleted DEFAULT(0);
END;

UPDATE NhanVien
SET IsDeleted = 0
WHERE IsDeleted IS NULL;
