-- Lugares de entrenamiento e inventario por lugar (P0 #4). D-005, D-015, D-014 y propuestas aprobadas P-01 a P-10.
-- Catálogo central de equipamiento (P-01): contenido de plataforma con las categorías iniciales de D-005.
-- Los elementos retirados se desactivan (active = false); no se borran.
CREATE TABLE equipment_category (
    code       text PRIMARY KEY,
    name       text    NOT NULL,
    sort_order integer NOT NULL
);
CREATE TABLE equipment_item (
    code          text PRIMARY KEY,
    category_code text    NOT NULL REFERENCES equipment_category (code),
    name          text    NOT NULL,
    sort_order    integer NOT NULL,
    active        boolean NOT NULL DEFAULT true
);
-- Lugar del alumno (D-005, D-015 §1). Sin dirección ni ubicación (P-04). Se archiva, nunca se borra (P-05).
-- Los límites de longitud y cantidad son configurables (P-09, af.places.*); aquí solo hay topes de seguridad.
CREATE TABLE training_place (
    id          uuid PRIMARY KEY,
    student_id  uuid        NOT NULL REFERENCES person (id),
    name        text        NOT NULL CHECK (char_length(name) BETWEEN 1 AND 200),
    kind        text        NOT NULL CHECK (kind IN ('GYM', 'CENTER', 'HOME', 'OTHER')),
    version     integer     NOT NULL CHECK (version >= 1),
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    archived_at timestamptz
);
CREATE INDEX training_place_student_ix ON training_place (student_id);
-- Nombre único entre los lugares activos del mismo alumno (P-09), sin distinguir mayúsculas.
CREATE UNIQUE INDEX training_place_active_name_uk ON training_place (student_id, lower(name)) WHERE archived_at IS NULL;
-- Inventario independiente por lugar: elementos del catálogo central.
CREATE TABLE place_equipment (
    place_id  uuid NOT NULL REFERENCES training_place (id),
    item_code text NOT NULL REFERENCES equipment_item (code),
    PRIMARY KEY (place_id, item_code)
);
-- Equipamiento adicional en texto libre (P-08): fuera del catálogo y de la compatibilidad automática de D-016.
CREATE TABLE place_custom_equipment (
    place_id uuid    NOT NULL REFERENCES training_place (id),
    position integer NOT NULL CHECK (position >= 1),
    label    text    NOT NULL CHECK (char_length(label) BETWEEN 1 AND 200),
    PRIMARY KEY (place_id, position)
);
GRANT SELECT ON equipment_category, equipment_item TO ${app_role};
-- Sin DELETE sobre training_place: el motor impide borrar lugares (P-05).
GRANT SELECT, INSERT, UPDATE ON training_place TO ${app_role};
GRANT SELECT, INSERT, DELETE ON place_equipment, place_custom_equipment TO ${app_role};

INSERT INTO equipment_category (code, name, sort_order) VALUES
    ('machines', 'Máquinas de musculación', 1),
    ('free_weights', 'Pesos libres', 2),
    ('racks_benches', 'Estructuras y bancos', 3),
    ('functional', 'Equipamiento funcional', 4),
    ('cardio', 'Equipamiento cardiovascular', 5),
    ('accessories', 'Accesorios', 6);
INSERT INTO equipment_item (code, category_code, name, sort_order) VALUES
    ('cable_high_low', 'machines', 'Polea alta y baja', 1),
    ('cable_dual_adjustable', 'machines', 'Polea doble regulable', 2),
    ('chest_press_machine', 'machines', 'Press de pecho en máquina', 3),
    ('chest_press_iso_lateral', 'machines', 'Press de pecho iso-lateral', 4),
    ('pec_deck', 'machines', 'Pec deck / contractor de pecho', 5),
    ('shoulder_press_machine', 'machines', 'Press de hombros', 6),
    ('leg_curl', 'machines', 'Leg curl sentado y acostado', 7),
    ('leg_extension', 'machines', 'Leg extension', 8),
    ('leg_press', 'machines', 'Prensa de piernas', 9),
    ('hack_squat', 'machines', 'Hack squat', 10),
    ('abductor_adductor', 'machines', 'Abductores y aductores', 11),
    ('back_arm_machines', 'machines', 'Máquinas para espalda y brazos', 12),
    ('olympic_barbell', 'free_weights', 'Barras olímpicas', 1),
    ('plates', 'free_weights', 'Discos', 2),
    ('dumbbells', 'free_weights', 'Mancuernas', 3),
    ('kettlebells', 'free_weights', 'Kettlebells', 4),
    ('power_rack', 'racks_benches', 'Rack o jaula de potencia', 1),
    ('smith_machine', 'racks_benches', 'Smith machine', 2),
    ('benches', 'racks_benches', 'Bancos planos y ajustables', 3),
    ('trx', 'functional', 'TRX', 1),
    ('rings', 'functional', 'Anillas', 2),
    ('boxes', 'functional', 'Cajones', 3),
    ('ropes', 'functional', 'Cuerdas', 4),
    ('medicine_balls', 'functional', 'Balones medicinales y wall balls', 5),
    ('treadmill', 'cardio', 'Cinta de correr', 1),
    ('stationary_bike', 'cardio', 'Bicicleta estática', 2),
    ('rower', 'cardio', 'Remo', 3),
    ('skierg', 'cardio', 'SkiErg', 4),
    ('air_bike', 'cardio', 'Air Bike', 5),
    ('resistance_bands', 'accessories', 'Bandas elásticas', 1),
    ('mats', 'accessories', 'Colchonetas', 2),
    ('other_accessories', 'accessories', 'Otros accesorios', 3);
