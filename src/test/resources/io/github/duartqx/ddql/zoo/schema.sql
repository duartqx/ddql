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
    diet jsonb,
    updated_at timestamp not null
);

create table keepers (
    id bigint generated always as identity primary key,
    badge_number bigint not null,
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
    barcode varchar not null unique,
    created_at timestamp not null
);

create unique index permits_visit_id_key on permits (visit_id) where visit_id is not null;

create table incidents (
    id bigint generated always as identity primary key,
    keeper_id bigint not null references keepers (id),
    incident_id varchar not null unique,
    parent bigint references incidents (id),
    animal_id bigint not null references animals (id),
    trace_id varchar not null,
    span_id varchar not null,
    created_at timestamp not null,
    state_updated_at timestamp not null,
    body varchar not null,
    state varchar not null,
    origin varchar not null,
    kind varchar not null,
    unique (kind, keeper_id, animal_id)
);

create table deliveries (
    id bigint generated always as identity primary key,
    delivery_id varchar not null unique,
    keeper_id bigint not null references keepers (id),
    source varchar not null,
    source_delivery_id varchar not null,
    delivered_at timestamp not null,
    created_at timestamp not null,
    constraint deliveries_source_key unique (keeper_id, source, source_delivery_id)
);

create table supplies (
    id bigint generated always as identity primary key,
    enclosure_id bigint not null references enclosures (id),
    permit_id bigint references permits (id),
    name varchar not null,
    description varchar,
    quantity bigint not null,
    unit_price bigint not null,
    amount bigint not null,
    created_at timestamp not null,
    updated_at timestamp not null
);

create table turnstiles (
    id bigint generated always as identity primary key,
    entries bigint not null default 0,
    opened_at timestamp not null default current_timestamp
);
