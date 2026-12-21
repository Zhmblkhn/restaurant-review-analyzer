-- Demo data for local development. Safe to run many times.
-- All users have the password demo12345, never load this file into a real database.

insert into organizations (name) values ('Дастархан'), ('Coffee Point')
on conflict do nothing;

insert into branches (organization_id, external_code, name, address, latitude, longitude)
select o.id, b.code, b.name, b.address, b.latitude, b.longitude
from (values
    ('Дастархан', 'BR-001', 'Дастархан Мәңгілік Ел', 'Астана, пр. Мәңгілік Ел, 40', 51.101900, 71.428600),
    ('Дастархан', 'BR-002', 'Дастархан Сарыарқа', 'Астана, пр. Сарыарқа, 12', 51.168800, 71.409300),
    ('Дастархан', 'BR-003', 'Дастархан Тұран', 'Астана, пр. Тұран, 37', 51.133400, 71.403500),
    ('Дастархан', 'BR-004', 'Дастархан Абай', 'Астана, пр. Абая, 63', null, null),
    ('Coffee Point', 'BR-001', 'Coffee Point Достық', 'Астана, ул. Достық, 9', 51.126700, 71.431200)
) as b (organization, code, name, address, latitude, longitude)
join organizations o on o.name = b.organization
on conflict do nothing;

insert into users (organization_id, email, password_hash, full_name, role)
select o.id, u.email, '$2a$10$kgPunwbXegQ8VfaLFv5T6ObHY4BOkMb0aq7SaYtNCZpS.Rta7KXfK', u.full_name, u.role
from (values
    ('Дастархан', 'owner@demo.kz', 'Айгерим Сапарова', 'owner'),
    ('Дастархан', 'manager@demo.kz', 'Данияр Ахметов', 'branch_manager'),
    ('Дастархан', 'admin@demo.kz', 'Елена Ким', 'administrator'),
    ('Coffee Point', 'owner2@demo.kz', 'Тимур Оспанов', 'owner')
) as u (organization, email, full_name, role)
join organizations o on o.name = u.organization
on conflict do nothing;

insert into user_branches (user_id, branch_id, can_import)
select u.id, b.id, true
from users u
join branches b on b.organization_id = u.organization_id and b.external_code = 'BR-001'
where u.email = 'manager@demo.kz'
on conflict do nothing;

insert into sources (branch_id, platform)
select b.id, p.platform
from branches b
join organizations o on o.id = b.organization_id and o.name in ('Дастархан', 'Coffee Point')
cross join (values ('2gis'), ('google')) as p (platform)
on conflict do nothing;

create temporary table demo_reviews (
    n        int,
    language varchar(16),
    rating   numeric(2, 1),
    text     text,
    aspects  text
);

insert into demo_reviews values
    (1, 'ru', 5, 'Очень вкусный плов, персонал вежливый.', 'food:positive,service:positive'),
    (2, 'ru', 2, 'Ждали заказ почти час, еда уже остыла.', 'speed:negative,food:negative'),
    (3, 'ru', 4, 'Уютно, приятная музыка, но цены выросли.', 'atmosphere:positive,price:negative'),
    (4, 'ru', 1, 'Столы липкие, в туалете грязно.', 'cleanliness:negative'),
    (5, 'ru', 5, 'Быстро обслужили, всё чисто.', 'speed:positive,cleanliness:positive'),
    (6, 'ru', 3, 'Цены средние, еда обычная.', 'price:neutral,food:neutral'),
    (7, 'kk', 5, 'Тамақ өте дәмді, қызмет көрсету де жақсы.', 'food:positive,service:positive'),
    (8, 'kk', 2, 'Бағасы қымбат, порциясы аз.', 'price:negative,food:negative'),
    (9, 'kk', 5, 'Іші таза әрі жайлы.', 'cleanliness:positive,atmosphere:positive'),
    (10, 'kk', 1, 'Тапсырысты бір сағат күттік, өте баяу.', 'speed:negative'),
    (11, 'kk', 2, 'Даяшылар сыпайы емес.', 'service:negative'),
    (12, 'mixed_ru_kk', 4, 'Тамақ дәмді, но ждали 30 минут.', 'food:positive,speed:negative'),
    (13, 'mixed_ru_kk', 5, 'Официант өте сыпайы, всё быстро принесли.', 'service:positive,speed:positive'),
    (14, 'mixed_ru_kk', 2, 'Үстелдер грязные, кассада очередь.', 'cleanliness:negative,speed:negative'),
    (15, 'mixed_ru_kk', 3, 'Бағасы нормальный, бірақ шумно.', 'price:neutral,atmosphere:negative'),
    (16, 'ru', 4, 'Были здесь в субботу с семьёй.', null);

insert into reviews (source_id, branch_id, external_id, review_date, language, rating, text, content_hash,
                     processing_status)
select s.id, s.branch_id, 'demo-' || r.n, date '2026-09-01' + (r.n * 7 + s.id * 11)::int % 90,
       r.language, r.rating, r.text, encode(sha256(convert_to(r.text, 'UTF8')), 'hex'), 'analyzed'
from demo_reviews r
join sources s on (r.n + s.id) % 3 <> 0
join branches b on b.id = s.branch_id
join organizations o on o.id = b.organization_id and o.name in ('Дастархан', 'Coffee Point')
on conflict do nothing;

-- these results are written by hand, they do not come from a model
insert into analyses (review_id, model_version)
select id, 'demo' from reviews where external_id like 'demo-%'
on conflict do nothing;

insert into aspect_results (analysis_id, aspect_code, polarity)
select a.id, split_part(aspect, ':', 1), split_part(aspect, ':', 2)
from demo_reviews d
cross join unnest(string_to_array(d.aspects, ',')) as aspect
join reviews r on r.external_id = 'demo-' || d.n
join analyses a on a.review_id = r.id and a.model_version = 'demo'
on conflict do nothing;

drop table demo_reviews;
