-- RailSakshi Supabase PostgreSQL Schema & Row-Level Security Policies
-- Apply this script in Supabase SQL Editor.

create extension if not exists "pgcrypto";

create table if not exists public.journeys (
    id uuid primary key,
    user_id uuid references auth.users(id) on delete cascade,
    device_client_id text,
    journey_type text not null check (journey_type in ('PNR', 'UTS', 'MANUAL')),
    identifier text not null,
    train_number text not null default '',
    train_name text not null default '',
    source text not null default '',
    destination text not null default '',
    journey_date text not null default '',
    status text not null check (status in ('ACTIVE', 'ARRIVAL_PENDING', 'COMPLETED', 'ARCHIVED')),
    is_verified boolean not null default false,
    created_at bigint not null,
    updated_at bigint not null
);

create index if not exists idx_journeys_user_id on public.journeys(user_id);
create index if not exists idx_journeys_identifier on public.journeys(identifier);

create table if not exists public.incidents (
    id uuid primary key,
    journey_id uuid not null references public.journeys(id) on delete cascade,
    user_id uuid references auth.users(id) on delete cascade,
    product_name text,
    brand text,
    package_size text,
    quantity integer not null default 1 check (quantity >= 1),
    printed_mrp numeric(10, 2),
    amount_demanded numeric(10, 2),
    amount_paid numeric(10, 2),
    purchase_completed boolean not null default true,
    status text not null,
    complaint_reference text,
    sync_version integer not null default 1,
    created_at bigint not null,
    updated_at bigint not null
);

create index if not exists idx_incidents_journey_id on public.incidents(journey_id);
create index if not exists idx_incidents_user_id on public.incidents(user_id);

create table if not exists public.evidences (
    id uuid primary key,
    incident_id uuid not null references public.incidents(id) on delete cascade,
    user_id uuid references auth.users(id) on delete cascade,
    evidence_type text not null check (evidence_type in ('VENDOR_AUDIO', 'PASSENGER_AUDIO', 'PRODUCT_IMAGE', 'RECEIPT_IMAGE', 'TICKET_IMAGE')),
    storage_object_path text,
    mime_type text not null,
    file_size bigint not null default 0,
    ocr_raw_text text,
    created_at bigint not null
);

create index if not exists idx_evidences_incident_id on public.evidences(incident_id);

create table if not exists public.transcripts (
    id uuid primary key,
    incident_id uuid not null references public.incidents(id) on delete cascade,
    evidence_id uuid not null references public.evidences(id) on delete cascade,
    user_id uuid references auth.users(id) on delete cascade,
    transcript_type text not null check (transcript_type in ('VENDOR_CONVERSATION', 'PASSENGER_STATEMENT')),
    language text not null,
    original_text text not null default '',
    corrected_text text,
    uncertainty_note text,
    created_at bigint not null
);

create index if not exists idx_transcripts_incident_id on public.transcripts(incident_id);

create table if not exists public.analyses (
    id uuid primary key,
    incident_id uuid not null unique references public.incidents(id) on delete cascade,
    user_id uuid references auth.users(id) on delete cascade,
    extracted_data jsonb not null default '{}'::jsonb,
    contradictions jsonb not null default '[]'::jsonb,
    missing_information jsonb not null default '[]'::jsonb,
    findings text not null,
    outcome text not null,
    verification_status text not null,
    price_source text,
    is_ai_enriched boolean not null default false,
    created_at bigint not null
);

create table if not exists public.reports (
    id uuid primary key,
    incident_id uuid not null unique references public.incidents(id) on delete cascade,
    user_id uuid references auth.users(id) on delete cascade,
    storage_object_path text,
    complaint_summary text not null,
    helpline_script text not null,
    passenger_approved boolean not null default false,
    created_at bigint not null
);

-- Enable Row Level Security across all user data tables
alter table public.journeys enable row level security;
alter table public.incidents enable row level security;
alter table public.evidences enable row level security;
alter table public.transcripts enable row level security;
alter table public.analyses enable row level security;
alter table public.reports enable row level security;

-- Authenticated passengers can read/write only their own records
create policy "journeys_owner_policy" on public.journeys
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "incidents_owner_policy" on public.incidents
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "evidences_owner_policy" on public.evidences
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "transcripts_owner_policy" on public.transcripts
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "analyses_owner_policy" on public.analyses
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "reports_owner_policy" on public.reports
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Private Storage Bucket (never public)
insert into storage.buckets (id, name, public)
values ('railsakshi-evidence', 'railsakshi-evidence', false)
on conflict (id) do nothing;

create policy "evidence_storage_owner_select" on storage.objects
    for select using (
        bucket_id = 'railsakshi-evidence'
        and auth.uid()::text = (storage.foldername(name))[1]
    );

create policy "evidence_storage_owner_insert" on storage.objects
    for insert with check (
        bucket_id = 'railsakshi-evidence'
        and auth.uid()::text = (storage.foldername(name))[1]
    );

create policy "evidence_storage_owner_delete" on storage.objects
    for delete using (
        bucket_id = 'railsakshi-evidence'
        and auth.uid()::text = (storage.foldername(name))[1]
    );
