create table enclosures (
    id bigint generated always as identity primary key,
    enclosure_id varchar not null unique,
    cleaned_at timestamp,
    inspected_at timestamp,
    renovated_at timestamp,
    keeper_reference varchar,
    internal_reference varchar,
    external_reference varchar,
    state varchar not null,
    updated_at timestamp not null
);

create table animals (
    id bigint generated always as identity primary key,
    tag_id varchar unique,
    state varchar not null,
    updated_at timestamp not null
);

create table keepers (
    id bigint generated always as identity primary key,
    account_id bigint not null,
    keeper_id varchar not null unique
);

create table visits (
    id bigint generated always as identity primary key,
    enclosure_id bigint not null references enclosures (id),
    zoo_id varchar not null,
    visit_id varchar not null unique,
    ticket_id varchar not null,
    visit_type varchar not null,
    amount bigint not null,
    created_at timestamp not null
);

create table feedings (
    id bigint generated always as identity primary key,
    visit_id bigint not null references visits (id),
    keeper_id bigint not null references keepers (id),
    feeding_id varchar not null unique,
    meal_type varchar not null,
    source varchar not null,
    source_id varchar not null,
    state varchar not null,
    requested_grams bigint not null,
    served_grams bigint,
    eaten_grams bigint,
    supplement varchar,
    enrichment varchar,
    leftovers bigint,
    enclosure_id bigint not null references enclosures (id),
    animal_id bigint not null references animals (id),
    keeper_reference varchar,
    internal_reference varchar,
    external_reference varchar,
    food_origin varchar,
    diet_class varchar,
    lot_number varchar,
    label_url varchar,
    served_at timestamp,
    finished_at timestamp,
    cleaned_at timestamp,
    batched_at timestamp,
    batch_grams bigint,
    note varchar,
    grade varchar,
    created_at timestamp not null,
    updated_at timestamp not null
);

create table permits (
    id bigint generated always as identity primary key,
    permit_id varchar not null unique,
    previous_id bigint references permits (id),
    version_type varchar not null,
    permit_type varchar not null,
    keeper_id bigint not null references keepers (id),
    enclosure_id bigint not null references enclosures (id),
    visit_id bigint references visits (id),
    fee bigint not null,
    expires_at timestamp,
    idempotency_key varchar not null unique,
    created_at timestamp not null
);
