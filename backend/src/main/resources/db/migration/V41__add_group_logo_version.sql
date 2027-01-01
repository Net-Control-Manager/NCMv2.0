-- Changes with every new picture (spec A3.3 AC2, AC6). Never the same again, also after a logo was
-- removed, so a page can tell whether the picture that it shows is still the right one.
ALTER TABLE group_logo ADD COLUMN version uuid NOT NULL DEFAULT gen_random_uuid();
