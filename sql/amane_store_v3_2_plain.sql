--
-- PostgreSQL database dump
--

\restrict toRoZUOvtNd30sEHJSBpUZj5jMxBqSADQXiwaFvcC6lIDEuHqaMCYHK7sBLWFLj

-- Dumped from database version 18.6
-- Dumped by pg_dump version 18.6

-- Started on 2026-12-18 05:38:35

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- TOC entry 2 (class 3079 OID 35932)
-- Name: pgcrypto; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS pgcrypto WITH SCHEMA public;


--
-- TOC entry 5412 (class 0 OID 0)
-- Dependencies: 2
-- Name: EXTENSION pgcrypto; Type: COMMENT; Schema: -; Owner: 
--

COMMENT ON EXTENSION pgcrypto IS 'cryptographic functions';


--
-- TOC entry 312 (class 1255 OID 35970)
-- Name: fn_audit_transaksi_status(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_audit_transaksi_status() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    v_actor_text TEXT;
    v_actor_user_id BIGINT;
    v_catatan TEXT;
BEGIN

    v_actor_text := NULLIF(
        current_setting('app.actor_user_id', TRUE),
        ''
    );

    IF v_actor_text IS NOT NULL THEN
        v_actor_user_id := v_actor_text::BIGINT;
    END IF;

    v_catatan := NULLIF(
        current_setting('app.audit_note', TRUE),
        ''
    );

    -- Catat transaksi yang baru dibuat
    IF TG_OP = 'INSERT' THEN

        INSERT INTO public.transaksi_status_log (
            id_transaksi,
            status_sebelumnya,
            status_baru,
            payment_status_sebelumnya,
            payment_status_baru,
            actor_user_id,
            catatan
        )
        VALUES (
            NEW.id_transaksi,
            NULL,
            NEW.status,
            NULL,
            NEW.payment_status,
            v_actor_user_id,
            v_catatan
        );

        RETURN NEW;
    END IF;

    -- Catat setiap perubahan status
    INSERT INTO public.transaksi_status_log (
        id_transaksi,
        status_sebelumnya,
        status_baru,
        payment_status_sebelumnya,
        payment_status_baru,
        actor_user_id,
        catatan
    )
    VALUES (
        NEW.id_transaksi,
        OLD.status,
        NEW.status,
        OLD.payment_status,
        NEW.payment_status,
        v_actor_user_id,
        v_catatan
    );

    RETURN NEW;
END;
$$;


ALTER FUNCTION public.fn_audit_transaksi_status() OWNER TO postgres;

--
-- TOC entry 313 (class 1255 OID 35971)
-- Name: fn_dashboard_pendapatan_bulanan(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_dashboard_pendapatan_bulanan() RETURNS TABLE(nama_bulan text, pendapatan numeric)
    LANGUAGE sql STABLE
    AS $$
    SELECT
        TO_CHAR(b.bulan, 'Mon') AS nama_bulan,

        COALESCE(
            SUM(t.total),
            0::NUMERIC
        ) AS pendapatan

    FROM GENERATE_SERIES(
        DATE_TRUNC('month', CURRENT_DATE)
            - INTERVAL '5 months',

        DATE_TRUNC('month', CURRENT_DATE),

        INTERVAL '1 month'
    ) AS b(bulan)

    LEFT JOIN public.transaksi t
        ON DATE_TRUNC('month', t.tanggal) = b.bulan
        AND UPPER(t.status) = 'SUCCESS'

    GROUP BY b.bulan

    ORDER BY b.bulan ASC;
$$;


ALTER FUNCTION public.fn_dashboard_pendapatan_bulanan() OWNER TO postgres;

--
-- TOC entry 314 (class 1255 OID 35972)
-- Name: fn_dashboard_ringkasan(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_dashboard_ringkasan() RETURNS TABLE(total_transaksi bigint, total_pendapatan numeric, total_customer bigint)
    LANGUAGE sql STABLE
    AS $$
    SELECT
        -- Total seluruh transaksi
        (
            SELECT COUNT(*)
            FROM public.transaksi
        ) AS total_transaksi,

        -- Total pendapatan transaksi SUCCESS
        COALESCE(
            (
                SELECT SUM(t.total)
                FROM public.transaksi t
                WHERE UPPER(t.status) = 'SUCCESS'
            ),
            0::NUMERIC
        ) AS total_pendapatan,

        -- Total seluruh akun Customer
        (
            SELECT COUNT(*)
            FROM public.users u
            WHERE UPPER(u.role) = 'CUSTOMER'
        ) AS total_customer;
$$;


ALTER FUNCTION public.fn_dashboard_ringkasan() OWNER TO postgres;

--
-- TOC entry 315 (class 1255 OID 35973)
-- Name: fn_dashboard_transaksi_terbaru(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_dashboard_transaksi_terbaru() RETURNS TABLE(id_transaksi bigint, kode_transaksi character varying, nama_customer character varying, nama_item text, total numeric, status character varying)
    LANGUAGE sql STABLE
    AS $$
    SELECT
        t.id_transaksi,
        t.kode_transaksi,
        u.nama AS nama_customer,

        COALESCE(
            STRING_AGG(
                DISTINCT dt.nama_item,
                ', '
            ),
            '-'
        ) AS nama_item,

        t.total,
        t.status

    FROM public.transaksi t

    JOIN public.users u
        ON t.id_user = u.user_id

    LEFT JOIN public."detailTransaksi" dt
        ON t.id_transaksi = dt.id_transaksi

    GROUP BY
        t.id_transaksi,
        t.kode_transaksi,
        u.nama,
        t.total,
        t.status,
        t.tanggal

    ORDER BY
        t.tanggal DESC,
        t.id_transaksi DESC

    LIMIT 5;
$$;


ALTER FUNCTION public.fn_dashboard_transaksi_terbaru() OWNER TO postgres;

--
-- TOC entry 316 (class 1255 OID 35974)
-- Name: fn_register_customer(character varying, character varying, text); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_register_customer(p_nama character varying, p_email character varying, p_password text) RETURNS TABLE(success boolean, message text, user_id bigint)
    LANGUAGE plpgsql
    AS $_$
DECLARE
    v_nama VARCHAR;
    v_email VARCHAR;
    v_user_id BIGINT;
    v_lock_nama BIGINT;
    v_lock_email BIGINT;
BEGIN

    -- =========================================
    -- NORMALISASI INPUT
    -- =========================================

    v_nama := BTRIM(p_nama);
    v_email := LOWER(BTRIM(p_email));

    -- =========================================
    -- VALIDASI INPUT KOSONG
    -- =========================================

    IF v_nama IS NULL OR v_nama = ''
       OR v_email IS NULL OR v_email = ''
       OR p_password IS NULL OR p_password = '' THEN

        RETURN QUERY SELECT
            FALSE,
            'Semua field wajib diisi.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    -- =========================================
    -- VALIDASI USERNAME
    -- =========================================

    IF CHAR_LENGTH(v_nama) < 3
       OR CHAR_LENGTH(v_nama) > 100 THEN

        RETURN QUERY SELECT
            FALSE,
            'Username harus terdiri dari 3-100 karakter.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    -- =========================================
    -- VALIDASI EMAIL
    -- =========================================

    IF CHAR_LENGTH(v_email) > 150
       OR v_email !~ '^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$' THEN

        RETURN QUERY SELECT
            FALSE,
            'Format email tidak valid.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    -- =========================================
    -- VALIDASI PASSWORD
    -- =========================================

    IF CHAR_LENGTH(p_password) < 8 THEN

        RETURN QUERY SELECT
            FALSE,
            'Password minimal 8 karakter.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    -- =========================================
    -- ADVISORY LOCK
    -- Mencegah registrasi bersamaan
    -- dengan username/email yang sama
    -- =========================================

	v_lock_nama := pg_catalog.hashtextextended(
    	'amane:username:' || LOWER(v_nama),
    	0::BIGINT
	);

	v_lock_email := pg_catalog.hashtextextended(
    	'amane:email:' || LOWER(v_email),
  	  	0::BIGINT
	);

    IF v_lock_nama = v_lock_email THEN

        PERFORM PG_ADVISORY_XACT_LOCK(v_lock_nama);

    ELSIF v_lock_nama < v_lock_email THEN

        PERFORM PG_ADVISORY_XACT_LOCK(v_lock_nama);
        PERFORM PG_ADVISORY_XACT_LOCK(v_lock_email);

    ELSE

        PERFORM PG_ADVISORY_XACT_LOCK(v_lock_email);
        PERFORM PG_ADVISORY_XACT_LOCK(v_lock_nama);

    END IF;

    -- =========================================
    -- CEK USERNAME
    -- =========================================

    IF EXISTS (
        SELECT 1
        FROM public.users u
        WHERE LOWER(u.nama) = LOWER(v_nama)
    ) THEN

        RETURN QUERY SELECT
            FALSE,
            'Username sudah digunakan.'::TEXT,
            NULL::BIGINT;

        RETURN;
    END IF;

    -- =========================================
    -- CEK EMAIL
    -- =========================================

    IF EXISTS (
        SELECT 1
        FROM public.users u
        WHERE LOWER(u.email) = LOWER(v_email)
    ) THEN

        RETURN QUERY SELECT
            FALSE,
            'Email sudah terdaftar.'::TEXT,
            NULL::BIGINT;

        RETURN;
    END IF;

    -- =========================================
    -- INSERT CUSTOMER
    -- =========================================

    INSERT INTO public.users AS u (
        nama,
        email,
        password_hash,
        role,
        sts_aktif
    )
    VALUES (
        v_nama,
        v_email,
        CRYPT(p_password, GEN_SALT('bf')),
        'CUSTOMER',
        'ACTIVE'
    )
    RETURNING u.user_id INTO v_user_id;

    -- =========================================
    -- REGISTRASI BERHASIL
    -- =========================================

    RETURN QUERY SELECT
        TRUE,
        'Registrasi berhasil.'::TEXT,
        v_user_id;

EXCEPTION

    WHEN UNIQUE_VIOLATION THEN

        RETURN QUERY SELECT
            FALSE,
            'Username atau email sudah digunakan.'::TEXT,
            NULL::BIGINT;

END;
$_$;


ALTER FUNCTION public.fn_register_customer(p_nama character varying, p_email character varying, p_password text) OWNER TO postgres;

--
-- TOC entry 300 (class 1255 OID 35975)
-- Name: fn_simpan_banner(character varying, character varying, character varying, bytea, integer, timestamp without time zone, timestamp without time zone, bigint, text, bigint); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_simpan_banner(p_judul character varying, p_nama_file character varying, p_mime_type character varying, p_gambar bytea, p_urutan integer, p_mulai_tampil timestamp without time zone, p_akhir_tampil timestamp without time zone, p_actor_user_id bigint, p_deskripsi text DEFAULT NULL::text, p_id_banner bigint DEFAULT NULL::bigint) RETURNS TABLE(success boolean, message text, result_id_banner bigint)
    LANGUAGE plpgsql
    AS $$
DECLARE
    v_role VARCHAR(10);
    v_status_admin VARCHAR(10);

    v_id_banner BIGINT;
    v_mime_type VARCHAR(50);
    v_mulai_tampil TIMESTAMP;
    v_urutan INTEGER;

BEGIN

    -- ======================================
    -- 1. VALIDASI ADMIN
    -- ======================================

    IF p_actor_user_id IS NULL THEN
        RETURN QUERY SELECT
            FALSE,
            'ID admin tidak ditemukan.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    SELECT u.role, u.sts_aktif
    INTO v_role, v_status_admin
    FROM public.users u
    WHERE u.user_id = p_actor_user_id;

    IF NOT FOUND THEN
        RETURN QUERY SELECT
            FALSE,
            'Admin tidak ditemukan.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    IF v_role <> 'ADMIN'
       OR v_status_admin <> 'ACTIVE' THEN
        RETURN QUERY SELECT
            FALSE,
            'Akun bukan admin aktif.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;


    -- ======================================
    -- 2. VALIDASI JUDUL
    -- ======================================

    IF p_judul IS NULL
       OR BTRIM(p_judul) = '' THEN
        RETURN QUERY SELECT
            FALSE,
            'Judul banner wajib diisi.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;


    -- ======================================
    -- 3. VALIDASI URUTAN DAN TANGGAL
    -- ======================================

    v_urutan := COALESCE(p_urutan, 1);

    v_mulai_tampil :=
        COALESCE(p_mulai_tampil, CURRENT_TIMESTAMP);

    IF v_urutan < 1 THEN
        RETURN QUERY SELECT
            FALSE,
            'Urutan banner minimal 1.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    IF p_akhir_tampil IS NOT NULL
       AND p_akhir_tampil <= v_mulai_tampil THEN
        RETURN QUERY SELECT
            FALSE,
            'Tanggal akhir harus setelah tanggal mulai.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;


    -- ======================================
    -- 4. VALIDASI GAMBAR
    -- ======================================

    IF p_gambar IS NOT NULL THEN

        v_mime_type :=
            LOWER(BTRIM(COALESCE(p_mime_type, '')));

        IF OCTET_LENGTH(p_gambar) < 1
           OR OCTET_LENGTH(p_gambar) > 5242880 THEN
            RETURN QUERY SELECT
                FALSE,
                'Ukuran gambar maksimal 5 MB.'::TEXT,
                NULL::BIGINT;
            RETURN;
        END IF;

        IF p_nama_file IS NULL
           OR BTRIM(p_nama_file) = '' THEN
            RETURN QUERY SELECT
                FALSE,
                'Nama file wajib diisi.'::TEXT,
                NULL::BIGINT;
            RETURN;
        END IF;

        IF v_mime_type NOT IN ('image/jpeg', 'image/png') THEN
            RETURN QUERY SELECT
                FALSE,
                'Format hanya JPG, JPEG, dan PNG.'::TEXT,
                NULL::BIGINT;
            RETURN;
        END IF;

        IF v_mime_type = 'image/png'
           AND SUBSTRING(p_gambar FROM 1 FOR 8)
               <> DECODE('89504E470D0A1A0A', 'hex') THEN
            RETURN QUERY SELECT
                FALSE,
                'Signature file PNG tidak valid.'::TEXT,
                NULL::BIGINT;
            RETURN;
        END IF;

        IF v_mime_type = 'image/jpeg'
           AND SUBSTRING(p_gambar FROM 1 FOR 3)
               <> DECODE('FFD8FF', 'hex') THEN
            RETURN QUERY SELECT
                FALSE,
                'Signature file JPEG tidak valid.'::TEXT,
                NULL::BIGINT;
            RETURN;
        END IF;

    END IF;


    -- ======================================
    -- 5. INSERT BANNER BARU
    -- ======================================

    IF p_id_banner IS NULL THEN

        IF p_gambar IS NULL THEN
            RETURN QUERY SELECT
                FALSE,
                'Gambar wajib diupload.'::TEXT,
                NULL::BIGINT;
            RETURN;
        END IF;

        INSERT INTO public.banner_home (
            judul,
            deskripsi,
            nama_file,
            mime_type,
            gambar,
            urutan,
            sts_aktif,
            mulai_tampil,
            akhir_tampil,
            created_by,
            updated_by
        )
        VALUES (
            BTRIM(p_judul),
            NULLIF(BTRIM(p_deskripsi), ''),
            BTRIM(p_nama_file),
            v_mime_type,
            p_gambar,
            v_urutan,
            'INACTIVE',
            v_mulai_tampil,
            p_akhir_tampil,
            p_actor_user_id,
            p_actor_user_id
        )
        RETURNING id_banner INTO v_id_banner;

        RETURN QUERY SELECT
            TRUE,
            'Banner berhasil disimpan. Status awal INACTIVE.'::TEXT,
            v_id_banner;

        RETURN;
    END IF;


    -- ======================================
    -- 6. UPDATE BANNER LAMA
    -- ======================================

    PERFORM 1
    FROM public.banner_home b
    WHERE b.id_banner = p_id_banner
    FOR UPDATE;

    IF NOT FOUND THEN
        RETURN QUERY SELECT
            FALSE,
            'Banner tidak ditemukan.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    UPDATE public.banner_home b
    SET
        judul = BTRIM(p_judul),

        deskripsi = NULLIF(
            BTRIM(p_deskripsi),
            ''
        ),

        nama_file = CASE
            WHEN p_gambar IS NOT NULL
            THEN BTRIM(p_nama_file)
            ELSE b.nama_file
        END,

        mime_type = CASE
            WHEN p_gambar IS NOT NULL
            THEN v_mime_type
            ELSE b.mime_type
        END,

        gambar = COALESCE(
            p_gambar,
            b.gambar
        ),

        urutan = v_urutan,
        mulai_tampil = v_mulai_tampil,
        akhir_tampil = p_akhir_tampil,
        updated_by = p_actor_user_id,
        tgl_updated = CURRENT_TIMESTAMP

    WHERE b.id_banner = p_id_banner

    RETURNING b.id_banner INTO v_id_banner;

    RETURN QUERY SELECT
        TRUE,
        'Banner berhasil diperbarui.'::TEXT,
        v_id_banner;

END;
$$;


ALTER FUNCTION public.fn_simpan_banner(p_judul character varying, p_nama_file character varying, p_mime_type character varying, p_gambar bytea, p_urutan integer, p_mulai_tampil timestamp without time zone, p_akhir_tampil timestamp without time zone, p_actor_user_id bigint, p_deskripsi text, p_id_banner bigint) OWNER TO postgres;

--
-- TOC entry 317 (class 1255 OID 35977)
-- Name: fn_simpan_barang(bigint, bigint, character varying, integer, numeric, character varying, character varying, character varying, character varying); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_simpan_barang(p_id_barang bigint, p_id_game bigint, p_nama_barang character varying, p_nominal integer, p_harga numeric, p_sts_aktif character varying, p_sku character varying, p_provider_sku character varying, p_delivery_mode character varying) RETURNS TABLE(success boolean, message text, id_barang bigint)
    LANGUAGE plpgsql
    AS $$
DECLARE
    v_id_barang BIGINT;
    v_nama_barang VARCHAR(100);
    v_sku VARCHAR(100);
    v_provider_sku VARCHAR(150);
    v_delivery_mode VARCHAR(6);
    v_sts_aktif VARCHAR(10);
BEGIN

    -- NORMALISASI INPUT
    v_nama_barang := NULLIF(TRIM(p_nama_barang), '');
    v_sku := NULLIF(TRIM(p_sku), '');
    v_provider_sku := NULLIF(TRIM(p_provider_sku), '');

    v_delivery_mode := COALESCE(
        NULLIF(TRIM(p_delivery_mode), ''),
        'MANUAL'
    );

    v_sts_aktif := COALESCE(
        NULLIF(TRIM(p_sts_aktif), ''),
        'ACTIVE'
    );

    -- VALIDASI GAME
    IF p_id_game IS NULL OR p_id_game <= 0 THEN
        RETURN QUERY
        SELECT FALSE, 'Game tidak valid.', NULL::BIGINT;
        RETURN;
    END IF;

    -- VALIDASI NAMA BARANG
    IF v_nama_barang IS NULL THEN
        RETURN QUERY
        SELECT FALSE, 'Nama barang wajib diisi.', NULL::BIGINT;
        RETURN;
    END IF;

    -- VALIDASI NOMINAL
    IF p_nominal IS NULL OR p_nominal < 0 THEN
        RETURN QUERY
        SELECT FALSE, 'Nominal tidak boleh negatif.', NULL::BIGINT;
        RETURN;
    END IF;

    -- VALIDASI HARGA
    IF p_harga IS NULL OR p_harga < 0 THEN
        RETURN QUERY
        SELECT FALSE, 'Harga tidak boleh negatif.', NULL::BIGINT;
        RETURN;
    END IF;

    -- VALIDASI STATUS
    IF v_sts_aktif NOT IN ('ACTIVE', 'INACTIVE') THEN
        RETURN QUERY
        SELECT FALSE, 'Status barang tidak valid.', NULL::BIGINT;
        RETURN;
    END IF;

    -- VALIDASI DELIVERY MODE
    IF v_delivery_mode NOT IN ('MANUAL', 'AUTO', 'BOTH') THEN
        RETURN QUERY
        SELECT FALSE, 'Delivery mode tidak valid.', NULL::BIGINT;
        RETURN;
    END IF;

    -- INSERT BARANG BARU
    IF COALESCE(p_id_barang, 0) <= 0 THEN

        INSERT INTO public.barang (
            id_game,
            nama_barang,
            nominal,
            harga,
            sts_aktif
        )
        VALUES (
            p_id_game,
            v_nama_barang,
            p_nominal,
            p_harga,
            v_sts_aktif
        )
        RETURNING barang.id_barang
        INTO v_id_barang;

    -- UPDATE BARANG LAMA
    ELSE

        UPDATE public.barang AS b
        SET
            id_game = p_id_game,
            nama_barang = v_nama_barang,
            nominal = p_nominal,
            harga = p_harga,
            sts_aktif = v_sts_aktif,
            tgl_updated = CURRENT_TIMESTAMP
        WHERE b.id_barang = p_id_barang
        RETURNING b.id_barang
        INTO v_id_barang;

        IF NOT FOUND THEN
            RETURN QUERY
            SELECT FALSE, 'Barang tidak ditemukan.', NULL::BIGINT;
            RETURN;
        END IF;

    END IF;

    -- INSERT / UPDATE DETAIL BARANG
    INSERT INTO public."detailBarang" (
        id_barang,
        sku,
        provider_sku,
        delivery_mode
    )
    VALUES (
        v_id_barang,
        v_sku,
        v_provider_sku,
        v_delivery_mode
    )
    ON CONFLICT ON CONSTRAINT "barangDetail_barang_id_key"
    DO UPDATE SET
        sku = EXCLUDED.sku,
        provider_sku = EXCLUDED.provider_sku,
        delivery_mode = EXCLUDED.delivery_mode;

    -- HASIL BERHASIL
    RETURN QUERY
    SELECT
        TRUE,
        'Data barang berhasil disimpan.',
        v_id_barang;

EXCEPTION
    WHEN unique_violation THEN
        RETURN QUERY
        SELECT
            FALSE,
            'SKU sudah digunakan oleh barang lain.',
            NULL::BIGINT;

    WHEN foreign_key_violation THEN
        RETURN QUERY
        SELECT
            FALSE,
            'Game tidak ditemukan atau memiliki relasi yang tidak valid.',
            NULL::BIGINT;

    WHEN OTHERS THEN
        RETURN QUERY
        SELECT
            FALSE,
            SQLERRM,
            NULL::BIGINT;

END;
$$;


ALTER FUNCTION public.fn_simpan_barang(p_id_barang bigint, p_id_game bigint, p_nama_barang character varying, p_nominal integer, p_harga numeric, p_sts_aktif character varying, p_sku character varying, p_provider_sku character varying, p_delivery_mode character varying) OWNER TO postgres;

--
-- TOC entry 318 (class 1255 OID 35978)
-- Name: fn_ubah_status_banner(bigint, character varying, bigint); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_ubah_status_banner(p_id_banner bigint, p_status_baru character varying, p_actor_user_id bigint) RETURNS TABLE(success boolean, message text, result_id_banner bigint)
    LANGUAGE plpgsql
    AS $$
DECLARE
    v_role VARCHAR(10);
    v_status_admin VARCHAR(10);
    v_status_lama VARCHAR(10);
    v_status_baru VARCHAR(10);

BEGIN

    -- ======================================
    -- 1. VALIDASI ADMIN
    -- ======================================

    IF p_actor_user_id IS NULL THEN
        RETURN QUERY SELECT
            FALSE,
            'ID admin tidak ditemukan.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    SELECT u.role, u.sts_aktif
    INTO v_role, v_status_admin
    FROM public.users u
    WHERE u.user_id = p_actor_user_id;

    IF NOT FOUND THEN
        RETURN QUERY SELECT
            FALSE,
            'Admin tidak ditemukan.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    IF v_role <> 'ADMIN'
       OR v_status_admin <> 'ACTIVE' THEN
        RETURN QUERY SELECT
            FALSE,
            'Akun bukan admin aktif.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;


    -- ======================================
    -- 2. VALIDASI STATUS
    -- ======================================

    v_status_baru :=
        UPPER(BTRIM(COALESCE(p_status_baru, '')));

    IF v_status_baru NOT IN ('ACTIVE', 'INACTIVE') THEN
        RETURN QUERY SELECT
            FALSE,
            'Status hanya ACTIVE atau INACTIVE.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;


    -- ======================================
    -- 3. LOCK DAN AMBIL STATUS LAMA
    -- ======================================

    SELECT b.sts_aktif
    INTO v_status_lama
    FROM public.banner_home b
    WHERE b.id_banner = p_id_banner
    FOR UPDATE;

    IF NOT FOUND THEN
        RETURN QUERY SELECT
            FALSE,
            'Banner tidak ditemukan.'::TEXT,
            NULL::BIGINT;
        RETURN;
    END IF;

    IF v_status_lama = v_status_baru THEN
        RETURN QUERY SELECT
            TRUE,
            'Status banner tidak mengalami perubahan.'::TEXT,
            p_id_banner;
        RETURN;
    END IF;


    -- ======================================
    -- 4. UPDATE STATUS
    -- ======================================

    UPDATE public.banner_home
    SET
        sts_aktif = v_status_baru,
        updated_by = p_actor_user_id,
        tgl_updated = CURRENT_TIMESTAMP
    WHERE id_banner = p_id_banner;

    RETURN QUERY SELECT
        TRUE,
        'Status banner berhasil diubah menjadi '
            || v_status_baru || '.',
        p_id_banner;

END;
$$;


ALTER FUNCTION public.fn_ubah_status_banner(p_id_banner bigint, p_status_baru character varying, p_actor_user_id bigint) OWNER TO postgres;

--
-- TOC entry 319 (class 1255 OID 35979)
-- Name: fn_update_payment_status_transaksi(bigint, character varying, bigint, text); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_update_payment_status_transaksi(p_id_transaksi bigint, p_payment_status_baru character varying, p_actor_user_id bigint, p_catatan text DEFAULT NULL::text) RETURNS TABLE(success boolean, message text)
    LANGUAGE plpgsql
    AS $$
DECLARE
    v_payment_lama VARCHAR(8);
    v_payment_baru VARCHAR(8);
    v_role VARCHAR(10);
    v_sts_aktif VARCHAR(10);
BEGIN
    v_payment_baru :=
        UPPER(BTRIM(COALESCE(p_payment_status_baru, '')));

    IF v_payment_baru NOT IN (
        'UNPAID',
        'PENDING',
        'PAID',
        'FAILED',
        'REFUNDED'
    ) THEN
        RETURN QUERY
        SELECT FALSE, 'Status pembayaran tidak valid.'::TEXT;
        RETURN;
    END IF;

    IF p_actor_user_id IS NULL THEN
        RETURN QUERY
        SELECT FALSE, 'ID admin tidak ditemukan.'::TEXT;
        RETURN;
    END IF;

    -- Validasi admin aktif
    SELECT u.role, u.sts_aktif
    INTO v_role, v_sts_aktif
    FROM public.users u
    WHERE u.user_id = p_actor_user_id;

    IF NOT FOUND THEN
        RETURN QUERY
        SELECT FALSE, 'Akun admin tidak ditemukan.'::TEXT;
        RETURN;
    END IF;

    IF v_role <> 'ADMIN' OR v_sts_aktif <> 'ACTIVE' THEN
        RETURN QUERY
        SELECT FALSE, 'Akun bukan admin aktif.'::TEXT;
        RETURN;
    END IF;

    -- Ambil payment status lama
    SELECT t.payment_status
    INTO v_payment_lama
    FROM public.transaksi t
    WHERE t.id_transaksi = p_id_transaksi
    FOR UPDATE;

    IF NOT FOUND THEN
        RETURN QUERY
        SELECT FALSE, 'Transaksi tidak ditemukan.'::TEXT;
        RETURN;
    END IF;

    IF v_payment_lama = v_payment_baru THEN
        RETURN QUERY
        SELECT FALSE, 'Status pembayaran tidak berubah.'::TEXT;
        RETURN;
    END IF;

    -- Identitas admin dan catatan untuk trigger
    PERFORM set_config(
        'app.actor_user_id',
        p_actor_user_id::TEXT,
        TRUE
    );

    PERFORM set_config(
        'app.audit_note',
        COALESCE(NULLIF(BTRIM(p_catatan), ''), ''),
        TRUE
    );

    UPDATE public.transaksi
    SET
        payment_status = v_payment_baru,
        updated_at = CURRENT_TIMESTAMP
    WHERE id_transaksi = p_id_transaksi;

    RETURN QUERY
    SELECT
        TRUE,
        FORMAT(
            'Status pembayaran berhasil diubah dari %s menjadi %s.',
            v_payment_lama,
            v_payment_baru
        );
END;
$$;


ALTER FUNCTION public.fn_update_payment_status_transaksi(p_id_transaksi bigint, p_payment_status_baru character varying, p_actor_user_id bigint, p_catatan text) OWNER TO postgres;

--
-- TOC entry 320 (class 1255 OID 35980)
-- Name: fn_update_status_transaksi(bigint, character varying, bigint, text); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.fn_update_status_transaksi(p_id_transaksi bigint, p_status_baru character varying, p_actor_user_id bigint, p_catatan text DEFAULT NULL::text) RETURNS TABLE(success boolean, message text)
    LANGUAGE plpgsql
    AS $$
DECLARE
    v_status_lama VARCHAR(10);
    v_status_baru VARCHAR(10);
    v_role VARCHAR(10);
    v_sts_aktif VARCHAR(10);
BEGIN
    v_status_baru := UPPER(BTRIM(COALESCE(p_status_baru, '')));

    IF v_status_baru NOT IN (
        'PENDING',
        'PROCESSING',
        'SUCCESS',
        'FAILED',
        'CANCELLED'
    ) THEN
        RETURN QUERY
        SELECT FALSE, 'Status transaksi tidak valid.'::TEXT;
        RETURN;
    END IF;

    IF p_actor_user_id IS NULL THEN
        RETURN QUERY
        SELECT FALSE, 'ID admin tidak ditemukan.'::TEXT;
        RETURN;
    END IF;

    -- Validasi admin aktif
    SELECT u.role, u.sts_aktif
    INTO v_role, v_sts_aktif
    FROM public.users u
    WHERE u.user_id = p_actor_user_id;

    IF NOT FOUND THEN
        RETURN QUERY
        SELECT FALSE, 'Akun admin tidak ditemukan.'::TEXT;
        RETURN;
    END IF;

    IF v_role <> 'ADMIN' OR v_sts_aktif <> 'ACTIVE' THEN
        RETURN QUERY
        SELECT FALSE, 'Akun bukan admin aktif.'::TEXT;
        RETURN;
    END IF;

    -- Ambil status lama sekaligus mengunci baris
    SELECT t.status
    INTO v_status_lama
    FROM public.transaksi t
    WHERE t.id_transaksi = p_id_transaksi
    FOR UPDATE;

    IF NOT FOUND THEN
        RETURN QUERY
        SELECT FALSE, 'Transaksi tidak ditemukan.'::TEXT;
        RETURN;
    END IF;

    IF v_status_lama = v_status_baru THEN
        RETURN QUERY
        SELECT FALSE, 'Status tidak mengalami perubahan.'::TEXT;
        RETURN;
    END IF;

    -- Identitas admin dan catatan untuk trigger
    PERFORM set_config(
        'app.actor_user_id',
        p_actor_user_id::TEXT,
        TRUE
    );

    PERFORM set_config(
        'app.audit_note',
        COALESCE(NULLIF(BTRIM(p_catatan), ''), ''),
        TRUE
    );

    -- Update akan otomatis dicatat oleh trigger
    UPDATE public.transaksi
    SET
        status = v_status_baru,
        updated_at = CURRENT_TIMESTAMP
    WHERE id_transaksi = p_id_transaksi;

    RETURN QUERY
    SELECT
        TRUE,
        FORMAT(
            'Status berhasil diubah dari %s menjadi %s.',
            v_status_lama,
            v_status_baru
        );
END;
$$;


ALTER FUNCTION public.fn_update_status_transaksi(p_id_transaksi bigint, p_status_baru character varying, p_actor_user_id bigint, p_catatan text) OWNER TO postgres;

--
-- TOC entry 321 (class 1255 OID 35981)
-- Name: login_user(character varying, character varying); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.login_user(p_nama character varying, p_password character varying) RETURNS TABLE(success boolean, message text, user_id bigint, nama character varying, role character varying)
    LANGUAGE plpgsql
    AS $$
DECLARE
    v_user public.users%ROWTYPE;
BEGIN
    -- Cari pengguna berdasarkan nama
    SELECT u.*
    INTO v_user
    FROM public.users u
    WHERE LOWER(u.nama) = LOWER(p_nama)
    LIMIT 1;

    -- Jika nama tidak ditemukan
    IF NOT FOUND THEN
        RETURN QUERY
        SELECT
            FALSE,
            'Nama pengguna tidak ditemukan'::TEXT,
            NULL::BIGINT,
            NULL::VARCHAR,
            NULL::VARCHAR;
        RETURN;
    END IF;

    -- Periksa status pengguna
    IF v_user.sts_aktif IS DISTINCT FROM 'ACTIVE' THEN
        RETURN QUERY
        SELECT
            FALSE,
            'Akun tidak aktif'::TEXT,
            NULL::BIGINT,
            NULL::VARCHAR,
            NULL::VARCHAR;
        RETURN;
    END IF;

    -- Periksa password bcrypt
    IF crypt(p_password, v_user.password_hash) <> v_user.password_hash THEN
        RETURN QUERY
        SELECT
            FALSE,
            'Password salah'::TEXT,
            NULL::BIGINT,
            NULL::VARCHAR,
            NULL::VARCHAR;
        RETURN;
    END IF;

    -- Login berhasil
    RETURN QUERY
    SELECT
        TRUE,
        'Login berhasil'::TEXT,
        v_user.user_id,
        v_user.nama,
        v_user.role;
END;
$$;


ALTER FUNCTION public.login_user(p_nama character varying, p_password character varying) OWNER TO postgres;

--
-- TOC entry 322 (class 1255 OID 35982)
-- Name: uuid_generate_v4(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.uuid_generate_v4() RETURNS uuid
    LANGUAGE c STRICT PARALLEL SAFE
    AS '$libdir/uuid-ossp', 'uuid_generate_v4';


ALTER FUNCTION public.uuid_generate_v4() OWNER TO postgres;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- TOC entry 220 (class 1259 OID 35983)
-- Name: banner_home; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.banner_home (
    id_banner bigint NOT NULL,
    judul character varying(150) NOT NULL,
    deskripsi text,
    nama_file character varying(255) NOT NULL,
    mime_type character varying(50) NOT NULL,
    gambar bytea NOT NULL,
    urutan integer DEFAULT 1 NOT NULL,
    sts_aktif character varying(10) DEFAULT 'INACTIVE'::character varying NOT NULL,
    mulai_tampil timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    akhir_tampil timestamp without time zone,
    created_by bigint,
    updated_by bigint,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    tgl_updated timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT banner_home_judul_check CHECK ((btrim((judul)::text) <> ''::text)),
    CONSTRAINT banner_home_mime_check CHECK (((mime_type)::text = ANY (ARRAY[('image/jpeg'::character varying)::text, ('image/png'::character varying)::text]))),
    CONSTRAINT banner_home_periode_check CHECK (((akhir_tampil IS NULL) OR (akhir_tampil > mulai_tampil))),
    CONSTRAINT banner_home_signature_check CHECK (((((mime_type)::text = 'image/png'::text) AND (SUBSTRING(gambar FROM 1 FOR 8) = decode('89504E470D0A1A0A'::text, 'hex'::text))) OR (((mime_type)::text = 'image/jpeg'::text) AND (SUBSTRING(gambar FROM 1 FOR 3) = decode('FFD8FF'::text, 'hex'::text))))),
    CONSTRAINT banner_home_size_check CHECK (((octet_length(gambar) >= 1) AND (octet_length(gambar) <= 5242880))),
    CONSTRAINT banner_home_status_check CHECK (((sts_aktif)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text]))),
    CONSTRAINT banner_home_urutan_check CHECK ((urutan >= 1))
);


ALTER TABLE public.banner_home OWNER TO postgres;

--
-- TOC entry 221 (class 1259 OID 36010)
-- Name: banner_home_id_banner_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.banner_home ALTER COLUMN id_banner ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.banner_home_id_banner_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 222 (class 1259 OID 36011)
-- Name: barang; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.barang (
    id_barang bigint CONSTRAINT barang_barang_id_not_null NOT NULL,
    id_game bigint CONSTRAINT barang_game_id_not_null NOT NULL,
    nama_barang character varying(100) NOT NULL,
    nominal integer NOT NULL,
    harga numeric(12,2) NOT NULL,
    sts_aktif character varying(10) DEFAULT 'ACTIVE'::character varying CONSTRAINT barang_status_not_null NOT NULL,
    tgl_created timestamp without time zone DEFAULT now() CONSTRAINT barang_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone,
    CONSTRAINT barang_harga_check CHECK ((harga >= (0)::numeric)),
    CONSTRAINT barang_nominal_check CHECK ((nominal >= 0)),
    CONSTRAINT barang_status_check CHECK (((sts_aktif)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


ALTER TABLE public.barang OWNER TO postgres;

--
-- TOC entry 223 (class 1259 OID 36026)
-- Name: detailBarang; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public."detailBarang" (
    id_detail_barang bigint CONSTRAINT "barangDetail_barang_detail_id_not_null" NOT NULL,
    id_barang bigint CONSTRAINT "barangDetail_barang_id_not_null" NOT NULL,
    sku character varying(100),
    provider_sku character varying(150),
    delivery_mode character varying(6) DEFAULT 'MANUAL'::character varying CONSTRAINT "barangDetail_delivery_mode_not_null" NOT NULL,
    additional_data jsonb,
    CONSTRAINT "barangDetail_delivery_mode_check" CHECK (((delivery_mode)::text = ANY (ARRAY[('MANUAL'::character varying)::text, ('AUTO'::character varying)::text, ('BOTH'::character varying)::text])))
);


ALTER TABLE public."detailBarang" OWNER TO postgres;

--
-- TOC entry 224 (class 1259 OID 36036)
-- Name: barangDetail_barang_detail_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public."detailBarang" ALTER COLUMN id_detail_barang ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public."barangDetail_barang_detail_id_seq"
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 225 (class 1259 OID 36037)
-- Name: barang_barang_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.barang ALTER COLUMN id_barang ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.barang_barang_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 226 (class 1259 OID 36038)
-- Name: bukti_pembayaran; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.bukti_pembayaran (
    id_bukti bigint CONSTRAINT bukti_pembayaran_bukti_id_not_null NOT NULL,
    id_pembayaran bigint CONSTRAINT bukti_pembayaran_pembayaran_id_not_null NOT NULL,
    file_path character varying(500) NOT NULL,
    original_filename character varying(255),
    mime_type character varying(100),
    uploaded_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    verified_by bigint,
    verified_at timestamp without time zone,
    status character varying(8) DEFAULT 'PENDING'::character varying NOT NULL,
    catatan_verifikasi text,
    CONSTRAINT bukti_pembayaran_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('APPROVED'::character varying)::text, ('REJECTED'::character varying)::text])))
);


ALTER TABLE public.bukti_pembayaran OWNER TO postgres;

--
-- TOC entry 227 (class 1259 OID 36051)
-- Name: bukti_pembayaran_bukti_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.bukti_pembayaran ALTER COLUMN id_bukti ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.bukti_pembayaran_bukti_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 228 (class 1259 OID 36052)
-- Name: detailGame; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public."detailGame" (
    id_detail_game bigint CONSTRAINT "gameDetail_game_detail_id_not_null" NOT NULL,
    id_game bigint CONSTRAINT "gameDetail_game_id_not_null" NOT NULL,
    platform character varying(50),
    requires_player_id boolean DEFAULT true CONSTRAINT "gameDetail_requires_player_id_not_null" NOT NULL,
    requires_server_id boolean DEFAULT false CONSTRAINT "gameDetail_requires_server_id_not_null" NOT NULL,
    provider_code character varying(100),
    additional_fields jsonb
);


ALTER TABLE public."detailGame" OWNER TO postgres;

--
-- TOC entry 229 (class 1259 OID 36063)
-- Name: detailPaket; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public."detailPaket" (
    id_paket_detail bigint CONSTRAINT paketdetail_paket_detail_id_not_null NOT NULL,
    id_paket bigint CONSTRAINT paketdetail_paket_id_not_null NOT NULL,
    id_barang bigint CONSTRAINT paketdetail_barang_id_not_null NOT NULL,
    jumlah integer CONSTRAINT paketdetail_jumlah_not_null NOT NULL,
    CONSTRAINT paketdetail_jumlah_check CHECK ((jumlah > 0))
);


ALTER TABLE public."detailPaket" OWNER TO postgres;

--
-- TOC entry 230 (class 1259 OID 36071)
-- Name: detailTransaksi; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public."detailTransaksi" (
    id_detail bigint CONSTRAINT transaksidetail_detail_id_not_null NOT NULL,
    id_transaksi bigint CONSTRAINT transaksidetail_transaksi_id_not_null NOT NULL,
    id_barang bigint,
    id_paket bigint,
    nama_item character varying(150) CONSTRAINT transaksidetail_nama_item_not_null NOT NULL,
    jenis_item character varying(6) CONSTRAINT transaksidetail_jenis_item_not_null NOT NULL,
    jumlah integer CONSTRAINT transaksidetail_jumlah_not_null NOT NULL,
    harga_satuan numeric(12,2) CONSTRAINT transaksidetail_harga_satuan_not_null NOT NULL,
    subtotal numeric(12,2) CONSTRAINT transaksidetail_subtotal_not_null NOT NULL,
    CONSTRAINT transaksidetail_check CHECK (((((jenis_item)::text = 'BARANG'::text) AND (id_barang IS NOT NULL) AND (id_paket IS NULL)) OR (((jenis_item)::text = 'PAKET'::text) AND (id_paket IS NOT NULL) AND (id_barang IS NULL)))),
    CONSTRAINT transaksidetail_check1 CHECK (((jumlah > 0) AND (harga_satuan >= (0)::numeric) AND (subtotal = ((jumlah)::numeric * harga_satuan)))),
    CONSTRAINT transaksidetail_jenis_item_check CHECK (((jenis_item)::text = ANY (ARRAY[('BARANG'::character varying)::text, ('PAKET'::character varying)::text])))
);


ALTER TABLE public."detailTransaksi" OWNER TO postgres;

--
-- TOC entry 231 (class 1259 OID 36084)
-- Name: game; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.game (
    id_game bigint CONSTRAINT game_game_id_not_null NOT NULL,
    nama_game character varying(100) NOT NULL,
    developer character varying(100),
    deskripsi text,
    sts_aktif character varying(10) DEFAULT 'ACTIVE'::character varying CONSTRAINT game_status_not_null NOT NULL,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT game_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone,
    CONSTRAINT game_status_check CHECK (((sts_aktif)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


ALTER TABLE public.game OWNER TO postgres;

--
-- TOC entry 232 (class 1259 OID 36096)
-- Name: gameDetail_game_detail_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public."detailGame" ALTER COLUMN id_detail_game ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public."gameDetail_game_detail_id_seq"
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 233 (class 1259 OID 36097)
-- Name: game_game_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.game ALTER COLUMN id_game ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.game_game_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 234 (class 1259 OID 36098)
-- Name: kontak; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.kontak (
    id_kontak bigint CONSTRAINT kontak_kontak_id_not_null NOT NULL,
    id_user bigint,
    jenis_kontak character varying(10) NOT NULL,
    nilai_kontak character varying(150) NOT NULL,
    label character varying(100),
    is_primary boolean DEFAULT false NOT NULL,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT kontak_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone,
    sts_aktif boolean DEFAULT true NOT NULL,
    CONSTRAINT kontak_jenis_kontak_check CHECK (((jenis_kontak)::text = ANY (ARRAY[('EMAIL'::character varying)::text, ('PHONE'::character varying)::text, ('WHATSAPP'::character varying)::text, ('OTHER'::character varying)::text])))
);


ALTER TABLE public.kontak OWNER TO postgres;

--
-- TOC entry 235 (class 1259 OID 36111)
-- Name: kontak_kontak_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.kontak ALTER COLUMN id_kontak ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.kontak_kontak_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 236 (class 1259 OID 36112)
-- Name: metodepembayaran; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.metodepembayaran (
    id_metode bigint CONSTRAINT metodepembayaran_metode_id_not_null NOT NULL,
    nama_metode character varying(100) NOT NULL,
    jenis character varying(7) NOT NULL,
    provider_code character varying(100),
    instruksi text,
    sts_aktif character varying(10) DEFAULT 'ACTIVE'::character varying CONSTRAINT metodepembayaran_status_not_null NOT NULL,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT metodepembayaran_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone,
    CONSTRAINT metodepembayaran_jenis_check CHECK (((jenis)::text = ANY (ARRAY[('MANUAL'::character varying)::text, ('GATEWAY'::character varying)::text]))),
    CONSTRAINT metodepembayaran_status_check CHECK (((sts_aktif)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


ALTER TABLE public.metodepembayaran OWNER TO postgres;

--
-- TOC entry 237 (class 1259 OID 36126)
-- Name: metodepembayaran_metode_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.metodepembayaran ALTER COLUMN id_metode ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.metodepembayaran_metode_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 238 (class 1259 OID 36127)
-- Name: paket; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.paket (
    id_paket bigint CONSTRAINT paket_paket_id_not_null NOT NULL,
    id_game bigint CONSTRAINT paket_game_id_not_null NOT NULL,
    nama_paket character varying(120) NOT NULL,
    deskripsi text,
    harga_paket numeric(12,2) NOT NULL,
    sts_aktif character varying(10) DEFAULT 'ACTIVE'::character varying CONSTRAINT paket_status_not_null NOT NULL,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT paket_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone,
    CONSTRAINT paket_harga_paket_check CHECK ((harga_paket >= (0)::numeric)),
    CONSTRAINT paket_status_check CHECK (((sts_aktif)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


ALTER TABLE public.paket OWNER TO postgres;

--
-- TOC entry 239 (class 1259 OID 36142)
-- Name: paket_paket_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.paket ALTER COLUMN id_paket ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.paket_paket_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 240 (class 1259 OID 36143)
-- Name: paketdetail_paket_detail_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public."detailPaket" ALTER COLUMN id_paket_detail ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.paketdetail_paket_detail_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 241 (class 1259 OID 36144)
-- Name: password_reset_otp; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.password_reset_otp (
    id_otp bigint NOT NULL,
    user_id bigint NOT NULL,
    otp_hash character varying(255) NOT NULL,
    reset_token_hash character varying(255),
    expires_at timestamp without time zone NOT NULL,
    attempt_count integer DEFAULT 0 NOT NULL,
    verified_at timestamp without time zone,
    used_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT password_reset_attempt_check CHECK ((attempt_count >= 0))
);


ALTER TABLE public.password_reset_otp OWNER TO postgres;

--
-- TOC entry 242 (class 1259 OID 36158)
-- Name: password_reset_otp_id_otp_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.password_reset_otp ALTER COLUMN id_otp ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.password_reset_otp_id_otp_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 243 (class 1259 OID 36159)
-- Name: payment_notification_log; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.payment_notification_log (
    id_notification bigint NOT NULL,
    id_pembayaran bigint,
    provider_order_id character varying(100) NOT NULL,
    provider_transaction_id character varying(150),
    event_key character varying(255) NOT NULL,
    transaction_status character varying(50),
    signature_valid boolean DEFAULT false NOT NULL,
    payload jsonb NOT NULL,
    processing_status character varying(15) DEFAULT 'RECEIVED'::character varying NOT NULL,
    processing_error text,
    received_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    processed_at timestamp without time zone,
    CONSTRAINT notification_processing_check CHECK (((processing_status)::text = ANY (ARRAY[('RECEIVED'::character varying)::text, ('PROCESSED'::character varying)::text, ('FAILED'::character varying)::text, ('IGNORED'::character varying)::text])))
);


ALTER TABLE public.payment_notification_log OWNER TO postgres;

--
-- TOC entry 244 (class 1259 OID 36175)
-- Name: payment_notification_log_id_notification_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.payment_notification_log ALTER COLUMN id_notification ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.payment_notification_log_id_notification_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 245 (class 1259 OID 36176)
-- Name: pembayaran; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.pembayaran (
    id_pembayaran bigint CONSTRAINT pembayaran_pembayaran_id_not_null NOT NULL,
    id_transaksi bigint CONSTRAINT pembayaran_transaksi_id_not_null NOT NULL,
    id_metode bigint CONSTRAINT pembayaran_metode_id_not_null NOT NULL,
    payment_reference character varying(150),
    nominal numeric(12,2) NOT NULL,
    status character varying(8) DEFAULT 'PENDING'::character varying NOT NULL,
    paid_at timestamp without time zone,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT pembayaran_created_at_not_null NOT NULL,
    provider_response jsonb,
    tgl_updated timestamp without time zone,
    CONSTRAINT pembayaran_nominal_check CHECK ((nominal >= (0)::numeric)),
    CONSTRAINT pembayaran_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('PAID'::character varying)::text, ('FAILED'::character varying)::text, ('EXPIRED'::character varying)::text, ('REFUNDED'::character varying)::text])))
);


ALTER TABLE public.pembayaran OWNER TO postgres;

--
-- TOC entry 246 (class 1259 OID 36191)
-- Name: pembayaran_pembayaran_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.pembayaran ALTER COLUMN id_pembayaran ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.pembayaran_pembayaran_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 247 (class 1259 OID 36192)
-- Name: sessions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.sessions (
    id_session bigint CONSTRAINT sessions_session_id_not_null NOT NULL,
    id_user bigint CONSTRAINT sessions_user_id_not_null NOT NULL,
    token_hash character varying(255) NOT NULL,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT sessions_created_at_not_null NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    revoked_at timestamp without time zone
);


ALTER TABLE public.sessions OWNER TO postgres;

--
-- TOC entry 248 (class 1259 OID 36201)
-- Name: sessions_session_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.sessions ALTER COLUMN id_session ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.sessions_session_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 249 (class 1259 OID 36202)
-- Name: topup_log; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.topup_log (
    id_topup_log bigint CONSTRAINT topup_log_topup_log_id_not_null NOT NULL,
    id_transaksi bigint CONSTRAINT topup_log_transaksi_id_not_null NOT NULL,
    id_detail bigint,
    attempt_no integer DEFAULT 1 NOT NULL,
    mode character varying(6) NOT NULL,
    status character varying(10) DEFAULT 'QUEUED'::character varying NOT NULL,
    provider_reference character varying(150),
    request_payload jsonb,
    response_payload jsonb,
    error_message text,
    started_at timestamp without time zone,
    finished_at timestamp without time zone,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT topup_log_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone,
    CONSTRAINT topup_log_attempt_no_check CHECK ((attempt_no > 0)),
    CONSTRAINT topup_log_mode_check CHECK (((mode)::text = ANY (ARRAY[('MANUAL'::character varying)::text, ('AUTO'::character varying)::text]))),
    CONSTRAINT topup_log_status_check CHECK (((status)::text = ANY (ARRAY[('QUEUED'::character varying)::text, ('PROCESSING'::character varying)::text, ('SUCCESS'::character varying)::text, ('FAILED'::character varying)::text, ('RETRY'::character varying)::text])))
);


ALTER TABLE public.topup_log OWNER TO postgres;

--
-- TOC entry 250 (class 1259 OID 36219)
-- Name: topup_log_topup_log_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.topup_log ALTER COLUMN id_topup_log ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.topup_log_topup_log_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 251 (class 1259 OID 36220)
-- Name: transaksi; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.transaksi (
    id_transaksi bigint CONSTRAINT transaksi_transaksi_id_not_null NOT NULL,
    kode_transaksi character varying(40) NOT NULL,
    id_user bigint CONSTRAINT transaksi_user_id_not_null NOT NULL,
    handled_by bigint,
    id_voucher bigint,
    id_metode bigint CONSTRAINT transaksi_metode_id_not_null NOT NULL,
    tanggal timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    id_player character varying(100) CONSTRAINT transaksi_player_id_not_null NOT NULL,
    id_server character varying(100),
    process_mode character varying(6) DEFAULT 'MANUAL'::character varying NOT NULL,
    status character varying(10) DEFAULT 'PENDING'::character varying NOT NULL,
    payment_status character varying(8) DEFAULT 'UNPAID'::character varying NOT NULL,
    subtotal numeric(12,2) DEFAULT 0 NOT NULL,
    diskon numeric(12,2) DEFAULT 0 NOT NULL,
    total numeric(12,2) DEFAULT 0 NOT NULL,
    provider_reference character varying(150),
    catatan text,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT transaksi_check CHECK (((subtotal >= (0)::numeric) AND (diskon >= (0)::numeric) AND (diskon <= subtotal) AND (total = (subtotal - diskon)))),
    CONSTRAINT transaksi_payment_status_check CHECK (((payment_status)::text = ANY (ARRAY[('UNPAID'::character varying)::text, ('PENDING'::character varying)::text, ('PAID'::character varying)::text, ('FAILED'::character varying)::text, ('REFUNDED'::character varying)::text]))),
    CONSTRAINT transaksi_process_mode_check CHECK (((process_mode)::text = ANY (ARRAY[('MANUAL'::character varying)::text, ('AUTO'::character varying)::text]))),
    CONSTRAINT transaksi_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('PROCESSING'::character varying)::text, ('SUCCESS'::character varying)::text, ('FAILED'::character varying)::text, ('CANCELLED'::character varying)::text])))
);


ALTER TABLE public.transaksi OWNER TO postgres;

--
-- TOC entry 252 (class 1259 OID 36250)
-- Name: transaksi_status_log; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.transaksi_status_log (
    id_status_log bigint CONSTRAINT transaksi_status_log_status_log_id_not_null NOT NULL,
    id_transaksi bigint CONSTRAINT transaksi_status_log_transaksi_id_not_null NOT NULL,
    status_sebelumnya character varying(30),
    status_baru character varying(30) NOT NULL,
    payment_status_sebelumnya character varying(30),
    payment_status_baru character varying(30),
    actor_user_id bigint,
    catatan text,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT transaksi_status_log_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone
);


ALTER TABLE public.transaksi_status_log OWNER TO postgres;

--
-- TOC entry 253 (class 1259 OID 36260)
-- Name: transaksi_status_log_status_log_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.transaksi_status_log ALTER COLUMN id_status_log ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.transaksi_status_log_status_log_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 254 (class 1259 OID 36261)
-- Name: transaksi_transaksi_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.transaksi ALTER COLUMN id_transaksi ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.transaksi_transaksi_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 255 (class 1259 OID 36262)
-- Name: transaksidetail_detail_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public."detailTransaksi" ALTER COLUMN id_detail ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.transaksidetail_detail_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 256 (class 1259 OID 36263)
-- Name: users; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.users (
    user_id bigint NOT NULL,
    nama character varying(100) NOT NULL,
    email character varying(150) NOT NULL,
    password_hash character varying(255) NOT NULL,
    role character varying(10) DEFAULT 'CUSTOMER'::character varying NOT NULL,
    sts_aktif character varying(10) DEFAULT 'ACTIVE'::character varying CONSTRAINT users_status_not_null NOT NULL,
    tgl_created timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT users_created_at_not_null NOT NULL,
    tgl_updated timestamp without time zone DEFAULT CURRENT_TIMESTAMP CONSTRAINT users_updated_at_not_null NOT NULL,
    CONSTRAINT users_role_check CHECK (((role)::text = ANY (ARRAY[('ADMIN'::character varying)::text, ('CUSTOMER'::character varying)::text]))),
    CONSTRAINT users_status_check CHECK (((sts_aktif)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text, ('BANNED'::character varying)::text])))
);


ALTER TABLE public.users OWNER TO postgres;

--
-- TOC entry 257 (class 1259 OID 36282)
-- Name: users_user_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.users ALTER COLUMN user_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.users_user_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 258 (class 1259 OID 36283)
-- Name: voucher; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.voucher (
    id_voucher bigint CONSTRAINT voucher_voucher_id_not_null NOT NULL,
    kode_voucher character varying(50) NOT NULL,
    tipe_diskon character varying(7) NOT NULL,
    nilai_diskon numeric(12,2) NOT NULL,
    min_transaksi numeric(12,2) DEFAULT 0 NOT NULL,
    maks_diskon numeric(12,2),
    kuota integer,
    mulai_berlaku timestamp without time zone NOT NULL,
    akhir_berlaku timestamp without time zone NOT NULL,
    sts_aktif character varying(10) DEFAULT 'ACTIVE'::character varying CONSTRAINT voucher_status_not_null NOT NULL,
    CONSTRAINT voucher_check CHECK ((((tipe_diskon)::text <> 'PERCENT'::text) OR (nilai_diskon <= (100)::numeric))),
    CONSTRAINT voucher_check1 CHECK ((akhir_berlaku > mulai_berlaku)),
    CONSTRAINT voucher_kuota_check CHECK (((kuota IS NULL) OR (kuota >= 0))),
    CONSTRAINT voucher_maks_diskon_check CHECK (((maks_diskon IS NULL) OR (maks_diskon >= (0)::numeric))),
    CONSTRAINT voucher_min_transaksi_check CHECK ((min_transaksi >= (0)::numeric)),
    CONSTRAINT voucher_nilai_diskon_check CHECK ((nilai_diskon > (0)::numeric)),
    CONSTRAINT voucher_status_check CHECK (((sts_aktif)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text]))),
    CONSTRAINT voucher_tipe_diskon_check CHECK (((tipe_diskon)::text = ANY (ARRAY[('PERCENT'::character varying)::text, ('FIXED'::character varying)::text])))
);


ALTER TABLE public.voucher OWNER TO postgres;

--
-- TOC entry 259 (class 1259 OID 36304)
-- Name: voucher_penggunaan; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.voucher_penggunaan (
    id_penggunaan_voucher bigint CONSTRAINT voucher_penggunaan_voucher_penggunaan_id_not_null NOT NULL,
    id_voucher bigint CONSTRAINT voucher_penggunaan_voucher_id_not_null NOT NULL,
    id_transaksi bigint CONSTRAINT voucher_penggunaan_transaksi_id_not_null NOT NULL,
    id_user bigint CONSTRAINT voucher_penggunaan_user_id_not_null NOT NULL,
    nominal_diskon numeric(12,2) NOT NULL,
    digunakan_pada timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT voucher_penggunaan_nominal_diskon_check CHECK ((nominal_diskon >= (0)::numeric))
);


ALTER TABLE public.voucher_penggunaan OWNER TO postgres;

--
-- TOC entry 260 (class 1259 OID 36315)
-- Name: voucher_penggunaan_voucher_penggunaan_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.voucher_penggunaan ALTER COLUMN id_penggunaan_voucher ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.voucher_penggunaan_voucher_penggunaan_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 261 (class 1259 OID 36316)
-- Name: voucher_voucher_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

ALTER TABLE public.voucher ALTER COLUMN id_voucher ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.voucher_voucher_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 262 (class 1259 OID 36317)
-- Name: vw_barang_admin; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.vw_barang_admin AS
 SELECT b.id_barang,
    b.id_game,
    g.nama_game,
    b.nama_barang,
    b.nominal,
    b.harga,
    b.sts_aktif,
    COALESCE(db.sku, ''::character varying) AS sku,
    COALESCE(db.provider_sku, ''::character varying) AS provider_sku,
    COALESCE(db.delivery_mode, 'MANUAL'::character varying) AS delivery_mode
   FROM ((public.barang b
     JOIN public.game g ON ((g.id_game = b.id_game)))
     LEFT JOIN public."detailBarang" db ON ((db.id_barang = b.id_barang)));


ALTER VIEW public.vw_barang_admin OWNER TO postgres;

--
-- TOC entry 5365 (class 0 OID 35983)
-- Dependencies: 220
-- Data for Name: banner_home; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.banner_home (id_banner, judul, deskripsi, nama_file, mime_type, gambar, urutan, sts_aktif, mulai_tampil, akhir_tampil, created_by, updated_by, tgl_created, tgl_updated) FROM stdin;
\.


--
-- TOC entry 5367 (class 0 OID 36011)
-- Dependencies: 222
-- Data for Name: barang; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.barang (id_barang, id_game, nama_barang, nominal, harga, sts_aktif, tgl_created, tgl_updated) FROM stdin;
2	1	172 Diamonds MLBB	172	40000.00	ACTIVE	2026-10-18 16:36:26.023889	\N
3	1	257 Diamonds MLBB	257	60000.00	ACTIVE	2026-10-18 16:36:26.023889	\N
4	2	100 Diamonds Free Fire	100	15000.00	ACTIVE	2026-10-18 16:36:26.023889	\N
5	2	Membership Mingguan Free Fire	1	30000.00	ACTIVE	2026-10-18 16:36:26.023889	\N
7	4	60 Genesis Crystals	60	16000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
8	4	300 Genesis Crystals	300	79000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
9	5	80 Tokens Honor of Kings	80	15000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
10	5	240 Tokens Honor of Kings	240	45000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
11	6	80 Robux	80	16000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
12	6	400 Robux	400	79000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
6	3	60 UC PUBG Mobile	60	16000.00	ACTIVE	2026-10-18 16:36:26.023889	2026-12-02 10:21:06.561161
1	1	86 Diamonds MLBBS	86	20000.00	ACTIVE	2026-10-18 16:36:26.023889	2026-12-09 12:14:16.591663
20	7	50 Diamonds	50	18500.00	ACTIVE	2026-12-18 01:54:07.485196	\N
21	7	150 Diamonds	150	55000.00	ACTIVE	2026-12-18 01:54:07.485196	\N
22	7	250 Diamonds	250	91000.00	ACTIVE	2026-12-18 01:54:07.485196	\N
23	7	500 Diamonds	500	185000.00	ACTIVE	2026-12-18 01:54:07.485196	\N
24	7	1000 Diamonds	1000	370000.00	ACTIVE	2026-12-18 01:54:07.485196	\N
25	7	1500 Diamonds	1500	545000.00	ACTIVE	2026-12-18 01:54:07.485196	\N
26	7	2500 Diamonds	2500	920000.00	ACTIVE	2026-12-18 01:54:07.485196	\N
27	7	Weekly Card	0	36500.00	ACTIVE	2026-12-18 01:54:07.485196	\N
28	7	Lukas's Battle Bounty	0	18500.00	ACTIVE	2026-12-18 01:54:07.485196	\N
29	7	Skin Special Pack	0	18500.00	ACTIVE	2026-12-18 01:54:07.485196	\N
\.


--
-- TOC entry 5371 (class 0 OID 36038)
-- Dependencies: 226
-- Data for Name: bukti_pembayaran; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.bukti_pembayaran (id_bukti, id_pembayaran, file_path, original_filename, mime_type, uploaded_at, verified_by, verified_at, status, catatan_verifikasi) FROM stdin;
1	1	uploads/demo/bukti-0001.jpg	bukti-demo-0001.jpg	image/jpeg	2026-10-18 16:36:26.023889	1	2026-10-16 16:36:26.023889	APPROVED	Bukti dummy untuk simulasi
2	2	uploads/demo/bukti-0002.jpg	bukti-demo-0002.jpg	image/jpeg	2026-10-18 16:36:26.023889	\N	\N	PENDING	Menunggu verifikasi
3	5	uploads/demo/bukti-0005.jpg	bukti-demo-0005.jpg	image/jpeg	2026-10-18 16:54:33.379513	\N	\N	PENDING	Bukti dummy menunggu verifikasi
\.


--
-- TOC entry 5368 (class 0 OID 36026)
-- Dependencies: 223
-- Data for Name: detailBarang; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public."detailBarang" (id_detail_barang, id_barang, sku, provider_sku, delivery_mode, additional_data) FROM stdin;
2	2	MLBB-DM-172	DEMO-ML-172	AUTO	{"region": "ID"}
3	3	MLBB-DM-257	DEMO-ML-257	AUTO	{"region": "ID"}
4	4	FF-DM-100	DEMO-FF-100	AUTO	{"region": "ID"}
5	5	FF-MEMBER-WEEK	DEMO-FF-WEEK	MANUAL	{"duration_days": 7}
7	7	GI-GC-060	DEMO-GI-060	AUTO	{"region": "ID"}
8	8	GI-GC-300	DEMO-GI-300	AUTO	{"region": "ID"}
9	9	HOK-TK-080	DEMO-HOK-080	BOTH	{"region": "ID"}
10	10	HOK-TK-240	DEMO-HOK-240	AUTO	{"region": "ID"}
11	11	RBX-080	DEMO-RBX-080	MANUAL	{"region": "ID"}
12	12	RBX-400	DEMO-RBX-400	BOTH	{"region": "ID"}
6	6	PUBGM-UC-060	DEMO-PUBGM-060	BOTH	{"region": "ID"}
1	1	MLBB-DM-086	DEMO-ML-086	BOTH	{"region": "ID"}
20	20	MCGG-50-DIAMONDS	MOONTON_MCGG	AUTO	\N
21	21	MCGG-150-DIAMONDS	MOONTON_MCGG	AUTO	\N
22	22	MCGG-250-DIAMONDS	MOONTON_MCGG	AUTO	\N
23	23	MCGG-500-DIAMONDS	MOONTON_MCGG	AUTO	\N
24	24	MCGG-1000-DIAMONDS	MOONTON_MCGG	AUTO	\N
25	25	MCGG-1500-DIAMONDS	MOONTON_MCGG	AUTO	\N
26	26	MCGG-2500-DIAMONDS	MOONTON_MCGG	AUTO	\N
27	27	MCGG-WEEKLY-CARD	MOONTON_MCGG	AUTO	\N
28	28	MCGG-LUKAS-S-BATTLE-BOUNTY	MOONTON_MCGG	AUTO	\N
29	29	MCGG-SKIN-SPECIAL-PACK	MOONTON_MCGG	AUTO	\N
\.


--
-- TOC entry 5373 (class 0 OID 36052)
-- Dependencies: 228
-- Data for Name: detailGame; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public."detailGame" (id_detail_game, id_game, platform, requires_player_id, requires_server_id, provider_code, additional_fields) FROM stdin;
1	1	Android/iOS	t	t	MLBB-DEMO	{"fields": ["player_id", "server_id"]}
2	2	Android/iOS	t	f	FF-DEMO	{"fields": ["player_id"]}
3	3	Android/iOS	t	f	PUBGM-DEMO	{"fields": ["player_id"]}
4	4	Android/iOS/PC	t	f	GI-DEMO	{"fields": ["player_id"]}
5	5	Android/iOS	t	f	HOK-DEMO	{"fields": ["player_id"]}
6	6	Android/iOS/PC	t	f	ROBLOX-DEMO	{"fields": ["player_id"]}
7	7	Android/iOS	t	f	MCGG	{"currency": "Diamond", "login_method": "Moonton Account"}
\.


--
-- TOC entry 5374 (class 0 OID 36063)
-- Dependencies: 229
-- Data for Name: detailPaket; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public."detailPaket" (id_paket_detail, id_paket, id_barang, jumlah) FROM stdin;
1	1	1	1
2	1	2	1
3	2	4	1
4	2	5	1
5	3	7	1
6	3	8	1
7	4	11	1
8	4	12	1
\.


--
-- TOC entry 5375 (class 0 OID 36071)
-- Dependencies: 230
-- Data for Name: detailTransaksi; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public."detailTransaksi" (id_detail, id_transaksi, id_barang, id_paket, nama_item, jenis_item, jumlah, harga_satuan, subtotal) FROM stdin;
1	1	1	\N	86 Diamonds MLBB	BARANG	1	20000.00	20000.00
2	2	\N	1	Paket Hemat MLBB	PAKET	1	55000.00	55000.00
3	3	2	\N	172 Diamonds MLBB	BARANG	1	40000.00	40000.00
4	4	7	\N	60 Genesis Crystals	BARANG	1	16000.00	16000.00
5	5	9	\N	80 Tokens Honor of Kings	BARANG	1	15000.00	15000.00
6	6	\N	4	Paket Roblox Combo	PAKET	1	90000.00	90000.00
\.


--
-- TOC entry 5376 (class 0 OID 36084)
-- Dependencies: 231
-- Data for Name: game; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.game (id_game, nama_game, developer, deskripsi, sts_aktif, tgl_created, tgl_updated) FROM stdin;
1	Mobile Legends: Bang Bang	Moonton	Game MOBA mobile	ACTIVE	2026-10-18 16:36:26.023889	\N
2	Free Fire	Garena	Game battle royale	ACTIVE	2026-10-18 16:36:26.023889	\N
3	PUBG Mobile	Level Infinite	Game battle royale	ACTIVE	2026-10-18 16:36:26.023889	\N
4	Genshin Impact	HoYoverse	Game action RPG; katalog top-up dummy	ACTIVE	2026-10-18 16:54:33.379513	\N
5	Honor of Kings	Tencent	Game MOBA; katalog top-up dummy	ACTIVE	2026-10-18 16:54:33.379513	\N
6	Roblox	Roblox Corporation	Platform game; katalog top-up dummy	ACTIVE	2026-10-18 16:54:33.379513	\N
7	Magic Chess Go Go	Moonton	Game strategi auto battler multiplayer yang menggabungkan hero Mobile Legends: Bang Bang dengan gameplay catur taktis dan santai. Pemain menyusun formasi hero, memilih sinergi, dan bertarung secara otomatis melawan pemain lain.	ACTIVE	2026-12-18 01:54:07.485196	\N
\.


--
-- TOC entry 5379 (class 0 OID 36098)
-- Dependencies: 234
-- Data for Name: kontak; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.kontak (id_kontak, id_user, jenis_kontak, nilai_kontak, label, is_primary, tgl_created, tgl_updated, sts_aktif) FROM stdin;
1	1	EMAIL	admin@amanestore.test	Email Admin	t	2026-10-18 16:36:26.023889	\N	t
2	2	WHATSAPP	081234567801	WhatsApp Utama	t	2026-10-18 16:36:26.023889	\N	t
3	3	EMAIL	mones@example.test	Email Customer	t	2026-10-18 16:36:26.023889	\N	t
4	3	PHONE	081234567802	Nomor Telepon	f	2026-10-18 16:36:26.023889	\N	t
\.


--
-- TOC entry 5381 (class 0 OID 36112)
-- Dependencies: 236
-- Data for Name: metodepembayaran; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.metodepembayaran (id_metode, nama_metode, jenis, provider_code, instruksi, sts_aktif, tgl_created, tgl_updated) FROM stdin;
1	Transfer Bank BCA	MANUAL	BCA-DEMO	Metode pembayaran simulasi	ACTIVE	2026-10-18 16:36:26.023889	\N
2	QRIS Demo	MANUAL	QRIS-DEMO	QRIS untuk pengujian saja	ACTIVE	2026-10-18 16:36:26.023889	\N
3	Payment Gateway Demo	GATEWAY	GATEWAY-DEMO	Belum terhubung ke gateway sungguhan	ACTIVE	2026-10-18 16:36:26.023889	\N
4	DANA Demo	MANUAL	DANA-DEMO	Metode simulasi untuk pengujian	ACTIVE	2026-10-18 16:54:33.379513	\N
5	Midtrans Demo	GATEWAY	MIDTRANS-DEMO	Gateway simulasi; belum terhubung ke layanan asli	ACTIVE	2026-10-18 16:54:33.379513	\N
\.


--
-- TOC entry 5383 (class 0 OID 36127)
-- Dependencies: 238
-- Data for Name: paket; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.paket (id_paket, id_game, nama_paket, deskripsi, harga_paket, sts_aktif, tgl_created, tgl_updated) FROM stdin;
1	1	Paket Hemat MLBB	Paket 86 + 172 Diamonds	55000.00	ACTIVE	2026-10-18 16:36:26.023889	\N
2	2	Paket Starter Free Fire	Paket 100 Diamonds + Membership Mingguan	42000.00	ACTIVE	2026-10-18 16:36:26.023889	\N
3	4	Paket Genshin Starter	Paket 60 + 300 Genesis Crystals	90000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
4	6	Paket Roblox Combo	Paket kombinasi 80 + 400 Robux	90000.00	ACTIVE	2026-10-18 16:54:33.379513	\N
\.


--
-- TOC entry 5386 (class 0 OID 36144)
-- Dependencies: 241
-- Data for Name: password_reset_otp; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.password_reset_otp (id_otp, user_id, otp_hash, reset_token_hash, expires_at, attempt_count, verified_at, used_at, created_at) FROM stdin;
\.


--
-- TOC entry 5388 (class 0 OID 36159)
-- Dependencies: 243
-- Data for Name: payment_notification_log; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.payment_notification_log (id_notification, id_pembayaran, provider_order_id, provider_transaction_id, event_key, transaction_status, signature_valid, payload, processing_status, processing_error, received_at, processed_at) FROM stdin;
\.


--
-- TOC entry 5390 (class 0 OID 36176)
-- Dependencies: 245
-- Data for Name: pembayaran; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.pembayaran (id_pembayaran, id_transaksi, id_metode, payment_reference, nominal, status, paid_at, tgl_created, provider_response, tgl_updated) FROM stdin;
1	1	1	PAY-DEMO-0001	18000.00	PAID	2026-10-16 16:36:26.023889	2026-10-18 16:36:26.023889	{"demo": true, "result": "success"}	\N
2	2	2	PAY-DEMO-0002	55000.00	PENDING	\N	2026-10-18 16:36:26.023889	{"demo": true, "result": "waiting"}	\N
3	3	3	PAY-DEMO-0003	35000.00	PAID	2026-10-18 12:36:26.023889	2026-10-18 16:36:26.023889	{"demo": true, "result": "success"}	\N
4	4	4	PAY-DEMO-0004	14400.00	PAID	2026-10-18 13:54:33.379513	2026-10-18 16:54:33.379513	{"demo": true, "result": "success"}	\N
5	5	2	PAY-DEMO-0005	15000.00	PENDING	\N	2026-10-18 16:54:33.379513	{"demo": true, "result": "waiting"}	\N
6	6	5	PAY-DEMO-0006	85000.00	PAID	2026-10-18 15:54:33.379513	2026-10-18 16:54:33.379513	{"demo": true, "result": "success"}	\N
\.


--
-- TOC entry 5392 (class 0 OID 36192)
-- Dependencies: 247
-- Data for Name: sessions; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.sessions (id_session, id_user, token_hash, tgl_created, expires_at, revoked_at) FROM stdin;
1	1	dummy-token-hash-admin-001	2026-10-18 16:36:26.023889	2026-10-19 16:36:26.023889	\N
2	2	dummy-token-hash-customer-002	2026-10-18 16:36:26.023889	2026-10-19 16:36:26.023889	\N
\.


--
-- TOC entry 5394 (class 0 OID 36202)
-- Dependencies: 249
-- Data for Name: topup_log; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.topup_log (id_topup_log, id_transaksi, id_detail, attempt_no, mode, status, provider_reference, request_payload, response_payload, error_message, started_at, finished_at, tgl_created, tgl_updated) FROM stdin;
1	1	1	1	AUTO	SUCCESS	PROV-DEMO-0001	{"sku": "DEMO-ML-086", "player_id": "123456789"}	{"demo": true, "status": "success"}	\N	2026-10-16 16:34:26.023889	2026-10-16 16:35:26.023889	2026-10-18 16:36:26.023889	\N
2	2	2	1	MANUAL	QUEUED	\N	{"package": "Paket Hemat MLBB"}	\N	\N	\N	\N	2026-10-18 16:36:26.023889	\N
3	3	3	1	AUTO	PROCESSING	PROV-DEMO-0003	{"sku": "DEMO-ML-172", "player_id": "123456789"}	{"demo": true, "status": "processing"}	\N	2026-10-18 12:36:26.023889	\N	2026-10-18 16:36:26.023889	\N
4	4	4	1	AUTO	SUCCESS	PROV-DEMO-0004	{"sku": "DEMO-GI-060", "player_id": "GI-PLAYER-12345"}	{"demo": true, "status": "success"}	\N	2026-10-18 13:52:33.379513	2026-10-18 13:53:33.379513	2026-10-18 16:54:33.379513	\N
5	5	5	1	MANUAL	QUEUED	\N	{"sku": "DEMO-HOK-080", "player_id": "HOK-PLAYER-67890"}	\N	\N	\N	\N	2026-10-18 16:54:33.379513	\N
6	6	6	1	AUTO	PROCESSING	PROV-DEMO-0006	{"package": "Paket Roblox Combo", "player_id": "ROBLOX-PLAYER-24680"}	{"demo": true, "status": "processing"}	\N	2026-10-18 15:54:33.379513	\N	2026-10-18 16:54:33.379513	\N
\.


--
-- TOC entry 5396 (class 0 OID 36220)
-- Dependencies: 251
-- Data for Name: transaksi; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.transaksi (id_transaksi, kode_transaksi, id_user, handled_by, id_voucher, id_metode, tanggal, id_player, id_server, process_mode, status, payment_status, subtotal, diskon, total, provider_reference, catatan, updated_at) FROM stdin;
3	AMN-DEMO-0003	2	1	2	3	2026-10-18 12:36:26.023889	123456789	1234	AUTO	PROCESSING	PAID	40000.00	5000.00	35000.00	PROV-DEMO-0003	Top-up sedang diproses	2026-10-18 16:36:26.023889
4	AMN-DEMO-0004	2	1	3	4	2026-10-18 13:54:33.379513	GI-PLAYER-12345	\N	AUTO	SUCCESS	PAID	16000.00	1600.00	14400.00	PROV-DEMO-0004	Transaksi Genshin dummy berhasil	2026-10-18 16:54:33.379513
5	AMN-DEMO-0005	3	\N	\N	2	2026-10-18 14:54:33.379513	HOK-PLAYER-67890	\N	MANUAL	PENDING	PENDING	15000.00	0.00	15000.00	\N	Menunggu pembayaran customer	2026-10-18 16:54:33.379513
1	AMN-DEMO-0001	2	1	1	1	2026-10-16 16:36:26.023889	123456789	1234	AUTO	SUCCESS	PAID	20000.00	2000.00	18000.00	PROV-DEMO-0001	Transaksi dummy berhasil	2026-10-18 16:36:26.023889
6	AMN-DEMO-0006	2	1	4	5	2026-10-18 15:54:33.379513	ROBLOX-PLAYER-24680	\N	AUTO	PENDING	PAID	90000.00	5000.00	85000.00	PROV-DEMO-0006	Pembayaran berhasil; top-up sedang diproses	2026-10-18 16:54:33.379513
2	AMN-DEMO-0002	3	\N	\N	2	2026-10-17 16:36:26.023889	987654321	\N	MANUAL	PENDING	PENDING	55000.00	0.00	55000.00	\N	Menunggu pembayaran	2026-12-13 20:36:09.090415
\.


--
-- TOC entry 5397 (class 0 OID 36250)
-- Dependencies: 252
-- Data for Name: transaksi_status_log; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.transaksi_status_log (id_status_log, id_transaksi, status_sebelumnya, status_baru, payment_status_sebelumnya, payment_status_baru, actor_user_id, catatan, tgl_created, tgl_updated) FROM stdin;
1	1	PENDING	SUCCESS	UNPAID	PAID	1	Simulasi transaksi berhasil	2026-10-18 16:36:26.023889	\N
2	2	\N	PENDING	\N	PENDING	3	Transaksi dibuat, menunggu pembayaran	2026-10-18 16:36:26.023889	\N
3	3	PENDING	PROCESSING	PENDING	PAID	1	Pembayaran dikonfirmasi	2026-10-18 16:36:26.023889	\N
4	4	PENDING	SUCCESS	PENDING	PAID	1	Simulasi top-up Genshin berhasil	2026-10-18 16:54:33.379513	\N
5	5	\N	PENDING	\N	PENDING	3	Transaksi Honor of Kings dibuat	2026-10-18 16:54:33.379513	\N
6	6	PENDING	PROCESSING	PENDING	PAID	1	Pembayaran Roblox dikonfirmasi	2026-10-18 16:54:33.379513	\N
7	2	PENDING	PROCESSING	PENDING	PENDING	6	Perubahan status transaksi melalui panel admin	2026-12-13 20:35:55.320765	\N
8	2	PROCESSING	PENDING	PENDING	PENDING	6	Perubahan status transaksi melalui panel admin	2026-12-13 20:35:59.87454	\N
9	2	PENDING	PENDING	PENDING	PAID	6	Perubahan status pembayaran melalui panel admin	2026-12-13 20:36:04.975862	\N
10	2	PENDING	PENDING	PAID	PENDING	6	Perubahan status pembayaran melalui panel admin	2026-12-13 20:36:09.090415	\N
\.


--
-- TOC entry 5401 (class 0 OID 36263)
-- Dependencies: 256
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.users (user_id, nama, email, password_hash, role, sts_aktif, tgl_created, tgl_updated) FROM stdin;
1	Admin Amane	admin@amanestore.test	$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy	ADMIN	ACTIVE	2026-10-18 16:36:26.023889	2026-10-18 16:36:26.023889
2	Mones Customer	mones@example.test	$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy	CUSTOMER	ACTIVE	2026-10-18 16:36:26.023889	2026-10-18 16:36:26.023889
3	Zeemon Customer	zeemon@example.test	$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy	CUSTOMER	ACTIVE	2026-10-18 16:36:26.023889	2026-10-18 16:36:26.023889
5	yanto karbu	yantokarbu@amane.test	$2a$06$dXPK.0tKRMUjA9Tq2wfGney.WHcU0y8CQ1I8ai6j/0fQ1WcBFDCne	ADMIN	ACTIVE	2026-11-06 09:29:57.220944	2026-11-06 09:29:57.220944
7	admin	admin1@amanestore.com	$2a$10$Rq4sloHrdxjtEBadQDQWJe3JV3k9OP/hKBXrd3pRpkH5lHe.MxjT2	ADMIN	ACTIVE	2026-11-07 21:09:29.46146	2026-11-07 21:09:29.46146
8	shernix	abogoboga@gmail.com	$2a$06$0jOCMo9oxCpFtUfX4cRJ1uqDSLUT.ViXTPoxlXfz7wej3IQZS0yly	CUSTOMER	ACTIVE	2026-11-30 21:38:45.23962	2026-11-30 21:38:45.23962
6	zeemon	zeemon2@amanestore.com	$2a$10$lagV2D9Bu0hgg/0tjvyQdOcM9fa3hn3fMAfa0if/scw0B2cw3kuVK	ADMIN	ACTIVE	2026-11-07 20:59:10.349541	2026-11-07 20:59:10.349541
20	zoey	zoey@gmail.com	$2a$06$b4uax/RLH1.5ttmQ5mXD0.iM/lELxaV4lDePeI.5vlBlHOg06yq7K	CUSTOMER	ACTIVE	2026-12-10 19:51:34.448163	2026-12-10 19:51:34.448163
9	jiban	jibanuhuy@gmail.com	$2a$06$PML8erOtWIz1/CI0B.X2e.Y4GErAz/W0EXp6bHjm5wYt9pQJTRBcm	CUSTOMER	ACTIVE	2026-12-09 17:46:02.104521	2026-12-09 17:46:02.104521
\.


--
-- TOC entry 5403 (class 0 OID 36283)
-- Dependencies: 258
-- Data for Name: voucher; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.voucher (id_voucher, kode_voucher, tipe_diskon, nilai_diskon, min_transaksi, maks_diskon, kuota, mulai_berlaku, akhir_berlaku, sts_aktif) FROM stdin;
1	AMANE10	PERCENT	10.00	15000.00	10000.00	100	2026-10-17 16:36:26.023889	2026-12-17 16:36:26.023889	ACTIVE
2	HEMAT5000	FIXED	5000.00	30000.00	\N	50	2026-10-17 16:36:26.023889	2026-11-17 16:36:26.023889	ACTIVE
3	GENSHIN10	PERCENT	10.00	15000.00	10000.00	200	2026-10-17 16:54:33.379513	2026-12-17 16:54:33.379513	ACTIVE
4	ROBLOX5000	FIXED	5000.00	30000.00	\N	100	2026-10-17 16:54:33.379513	2026-12-17 16:54:33.379513	ACTIVE
\.


--
-- TOC entry 5404 (class 0 OID 36304)
-- Dependencies: 259
-- Data for Name: voucher_penggunaan; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.voucher_penggunaan (id_penggunaan_voucher, id_voucher, id_transaksi, id_user, nominal_diskon, digunakan_pada) FROM stdin;
1	1	1	2	2000.00	2026-10-18 16:36:26.023889
2	2	3	2	5000.00	2026-10-18 16:36:26.023889
3	3	4	2	1600.00	2026-10-18 16:54:33.379513
4	4	6	2	5000.00	2026-10-18 16:54:33.379513
\.


--
-- TOC entry 5413 (class 0 OID 0)
-- Dependencies: 221
-- Name: banner_home_id_banner_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.banner_home_id_banner_seq', 1, false);


--
-- TOC entry 5414 (class 0 OID 0)
-- Dependencies: 224
-- Name: barangDetail_barang_detail_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public."barangDetail_barang_detail_id_seq"', 29, true);


--
-- TOC entry 5415 (class 0 OID 0)
-- Dependencies: 225
-- Name: barang_barang_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.barang_barang_id_seq', 29, true);


--
-- TOC entry 5416 (class 0 OID 0)
-- Dependencies: 227
-- Name: bukti_pembayaran_bukti_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.bukti_pembayaran_bukti_id_seq', 3, true);


--
-- TOC entry 5417 (class 0 OID 0)
-- Dependencies: 232
-- Name: gameDetail_game_detail_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public."gameDetail_game_detail_id_seq"', 7, true);


--
-- TOC entry 5418 (class 0 OID 0)
-- Dependencies: 233
-- Name: game_game_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.game_game_id_seq', 7, true);


--
-- TOC entry 5419 (class 0 OID 0)
-- Dependencies: 235
-- Name: kontak_kontak_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.kontak_kontak_id_seq', 4, true);


--
-- TOC entry 5420 (class 0 OID 0)
-- Dependencies: 237
-- Name: metodepembayaran_metode_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.metodepembayaran_metode_id_seq', 5, true);


--
-- TOC entry 5421 (class 0 OID 0)
-- Dependencies: 239
-- Name: paket_paket_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.paket_paket_id_seq', 4, true);


--
-- TOC entry 5422 (class 0 OID 0)
-- Dependencies: 240
-- Name: paketdetail_paket_detail_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.paketdetail_paket_detail_id_seq', 8, true);


--
-- TOC entry 5423 (class 0 OID 0)
-- Dependencies: 242
-- Name: password_reset_otp_id_otp_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.password_reset_otp_id_otp_seq', 1, false);


--
-- TOC entry 5424 (class 0 OID 0)
-- Dependencies: 244
-- Name: payment_notification_log_id_notification_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.payment_notification_log_id_notification_seq', 1, false);


--
-- TOC entry 5425 (class 0 OID 0)
-- Dependencies: 246
-- Name: pembayaran_pembayaran_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.pembayaran_pembayaran_id_seq', 6, true);


--
-- TOC entry 5426 (class 0 OID 0)
-- Dependencies: 248
-- Name: sessions_session_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.sessions_session_id_seq', 2, true);


--
-- TOC entry 5427 (class 0 OID 0)
-- Dependencies: 250
-- Name: topup_log_topup_log_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.topup_log_topup_log_id_seq', 6, true);


--
-- TOC entry 5428 (class 0 OID 0)
-- Dependencies: 253
-- Name: transaksi_status_log_status_log_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.transaksi_status_log_status_log_id_seq', 10, true);


--
-- TOC entry 5429 (class 0 OID 0)
-- Dependencies: 254
-- Name: transaksi_transaksi_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.transaksi_transaksi_id_seq', 6, true);


--
-- TOC entry 5430 (class 0 OID 0)
-- Dependencies: 255
-- Name: transaksidetail_detail_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.transaksidetail_detail_id_seq', 6, true);


--
-- TOC entry 5431 (class 0 OID 0)
-- Dependencies: 257
-- Name: users_user_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.users_user_id_seq', 10, true);


--
-- TOC entry 5432 (class 0 OID 0)
-- Dependencies: 260
-- Name: voucher_penggunaan_voucher_penggunaan_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.voucher_penggunaan_voucher_penggunaan_id_seq', 4, true);


--
-- TOC entry 5433 (class 0 OID 0)
-- Dependencies: 261
-- Name: voucher_voucher_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.voucher_voucher_id_seq', 4, true);


--
-- TOC entry 5103 (class 2606 OID 36323)
-- Name: banner_home banner_home_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.banner_home
    ADD CONSTRAINT banner_home_pkey PRIMARY KEY (id_banner);


--
-- TOC entry 5109 (class 2606 OID 36325)
-- Name: detailBarang barangDetail_barang_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailBarang"
    ADD CONSTRAINT "barangDetail_barang_id_key" UNIQUE (id_barang);


--
-- TOC entry 5111 (class 2606 OID 36327)
-- Name: detailBarang barangDetail_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailBarang"
    ADD CONSTRAINT "barangDetail_pkey" PRIMARY KEY (id_detail_barang);


--
-- TOC entry 5113 (class 2606 OID 36329)
-- Name: detailBarang barangDetail_sku_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailBarang"
    ADD CONSTRAINT "barangDetail_sku_key" UNIQUE (sku);


--
-- TOC entry 5106 (class 2606 OID 36331)
-- Name: barang barang_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.barang
    ADD CONSTRAINT barang_pkey PRIMARY KEY (id_barang);


--
-- TOC entry 5115 (class 2606 OID 36333)
-- Name: bukti_pembayaran bukti_pembayaran_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.bukti_pembayaran
    ADD CONSTRAINT bukti_pembayaran_pkey PRIMARY KEY (id_bukti);


--
-- TOC entry 5118 (class 2606 OID 36335)
-- Name: detailGame gameDetail_game_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailGame"
    ADD CONSTRAINT "gameDetail_game_id_key" UNIQUE (id_game);


--
-- TOC entry 5120 (class 2606 OID 36337)
-- Name: detailGame gameDetail_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailGame"
    ADD CONSTRAINT "gameDetail_pkey" PRIMARY KEY (id_detail_game);


--
-- TOC entry 5129 (class 2606 OID 36339)
-- Name: game game_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.game
    ADD CONSTRAINT game_pkey PRIMARY KEY (id_game);


--
-- TOC entry 5132 (class 2606 OID 36341)
-- Name: kontak kontak_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kontak
    ADD CONSTRAINT kontak_pkey PRIMARY KEY (id_kontak);


--
-- TOC entry 5134 (class 2606 OID 36343)
-- Name: metodepembayaran metodepembayaran_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.metodepembayaran
    ADD CONSTRAINT metodepembayaran_pkey PRIMARY KEY (id_metode);


--
-- TOC entry 5137 (class 2606 OID 36345)
-- Name: paket paket_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.paket
    ADD CONSTRAINT paket_pkey PRIMARY KEY (id_paket);


--
-- TOC entry 5122 (class 2606 OID 36347)
-- Name: detailPaket paketdetail_paket_id_barang_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailPaket"
    ADD CONSTRAINT paketdetail_paket_id_barang_id_key UNIQUE (id_paket, id_barang);


--
-- TOC entry 5124 (class 2606 OID 36349)
-- Name: detailPaket paketdetail_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailPaket"
    ADD CONSTRAINT paketdetail_pkey PRIMARY KEY (id_paket_detail);


--
-- TOC entry 5141 (class 2606 OID 36351)
-- Name: password_reset_otp password_reset_otp_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.password_reset_otp
    ADD CONSTRAINT password_reset_otp_pkey PRIMARY KEY (id_otp);


--
-- TOC entry 5145 (class 2606 OID 36353)
-- Name: payment_notification_log payment_notification_log_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payment_notification_log
    ADD CONSTRAINT payment_notification_log_pkey PRIMARY KEY (id_notification);


--
-- TOC entry 5149 (class 2606 OID 36355)
-- Name: pembayaran pembayaran_payment_reference_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pembayaran
    ADD CONSTRAINT pembayaran_payment_reference_key UNIQUE (payment_reference);


--
-- TOC entry 5151 (class 2606 OID 36357)
-- Name: pembayaran pembayaran_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pembayaran
    ADD CONSTRAINT pembayaran_pkey PRIMARY KEY (id_pembayaran);


--
-- TOC entry 5154 (class 2606 OID 36359)
-- Name: sessions sessions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_pkey PRIMARY KEY (id_session);


--
-- TOC entry 5156 (class 2606 OID 36361)
-- Name: sessions sessions_token_hash_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_token_hash_key UNIQUE (token_hash);


--
-- TOC entry 5159 (class 2606 OID 36363)
-- Name: topup_log topup_log_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.topup_log
    ADD CONSTRAINT topup_log_pkey PRIMARY KEY (id_topup_log);


--
-- TOC entry 5161 (class 2606 OID 36365)
-- Name: topup_log topup_log_transaksi_id_detail_id_attempt_no_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.topup_log
    ADD CONSTRAINT topup_log_transaksi_id_detail_id_attempt_no_key UNIQUE (id_transaksi, id_detail, attempt_no);


--
-- TOC entry 5167 (class 2606 OID 36367)
-- Name: transaksi transaksi_kode_transaksi_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi
    ADD CONSTRAINT transaksi_kode_transaksi_key UNIQUE (kode_transaksi);


--
-- TOC entry 5169 (class 2606 OID 36369)
-- Name: transaksi transaksi_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi
    ADD CONSTRAINT transaksi_pkey PRIMARY KEY (id_transaksi);


--
-- TOC entry 5172 (class 2606 OID 36371)
-- Name: transaksi_status_log transaksi_status_log_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi_status_log
    ADD CONSTRAINT transaksi_status_log_pkey PRIMARY KEY (id_status_log);


--
-- TOC entry 5127 (class 2606 OID 36373)
-- Name: detailTransaksi transaksidetail_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailTransaksi"
    ADD CONSTRAINT transaksidetail_pkey PRIMARY KEY (id_detail);


--
-- TOC entry 5174 (class 2606 OID 36375)
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- TOC entry 5176 (class 2606 OID 36377)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);


--
-- TOC entry 5178 (class 2606 OID 36379)
-- Name: voucher voucher_kode_voucher_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.voucher
    ADD CONSTRAINT voucher_kode_voucher_key UNIQUE (kode_voucher);


--
-- TOC entry 5182 (class 2606 OID 36381)
-- Name: voucher_penggunaan voucher_penggunaan_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.voucher_penggunaan
    ADD CONSTRAINT voucher_penggunaan_pkey PRIMARY KEY (id_penggunaan_voucher);


--
-- TOC entry 5184 (class 2606 OID 36383)
-- Name: voucher_penggunaan voucher_penggunaan_transaksi_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.voucher_penggunaan
    ADD CONSTRAINT voucher_penggunaan_transaksi_id_key UNIQUE (id_transaksi);


--
-- TOC entry 5180 (class 2606 OID 36385)
-- Name: voucher voucher_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.voucher
    ADD CONSTRAINT voucher_pkey PRIMARY KEY (id_voucher);


--
-- TOC entry 5104 (class 1259 OID 36386)
-- Name: idx_banner_home_active; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_banner_home_active ON public.banner_home USING btree (urutan, id_banner) WHERE ((sts_aktif)::text = 'ACTIVE'::text);


--
-- TOC entry 5107 (class 1259 OID 36387)
-- Name: idx_barang_game; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_barang_game ON public.barang USING btree (id_game);


--
-- TOC entry 5116 (class 1259 OID 36388)
-- Name: idx_bukti_pembayaran; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_bukti_pembayaran ON public.bukti_pembayaran USING btree (id_pembayaran);


--
-- TOC entry 5130 (class 1259 OID 36389)
-- Name: idx_kontak_user; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_kontak_user ON public.kontak USING btree (id_user);


--
-- TOC entry 5135 (class 1259 OID 36390)
-- Name: idx_paket_game; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_paket_game ON public.paket USING btree (id_game);


--
-- TOC entry 5138 (class 1259 OID 36391)
-- Name: idx_password_reset_expiry; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_password_reset_expiry ON public.password_reset_otp USING btree (expires_at);


--
-- TOC entry 5139 (class 1259 OID 36392)
-- Name: idx_password_reset_user; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_password_reset_user ON public.password_reset_otp USING btree (user_id);


--
-- TOC entry 5142 (class 1259 OID 36393)
-- Name: idx_payment_notification_order; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_payment_notification_order ON public.payment_notification_log USING btree (provider_order_id);


--
-- TOC entry 5143 (class 1259 OID 36394)
-- Name: idx_payment_notification_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_payment_notification_status ON public.payment_notification_log USING btree (processing_status);


--
-- TOC entry 5147 (class 1259 OID 36395)
-- Name: idx_pembayaran_transaksi; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_pembayaran_transaksi ON public.pembayaran USING btree (id_transaksi);


--
-- TOC entry 5152 (class 1259 OID 36396)
-- Name: idx_sessions_user; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_sessions_user ON public.sessions USING btree (id_user);


--
-- TOC entry 5170 (class 1259 OID 36397)
-- Name: idx_statuslog_transaksi; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_statuslog_transaksi ON public.transaksi_status_log USING btree (id_transaksi, tgl_created);


--
-- TOC entry 5157 (class 1259 OID 36398)
-- Name: idx_topup_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_topup_status ON public.topup_log USING btree (status);


--
-- TOC entry 5162 (class 1259 OID 36399)
-- Name: idx_transaksi_provider; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_transaksi_provider ON public.transaksi USING btree (provider_reference);


--
-- TOC entry 5163 (class 1259 OID 36400)
-- Name: idx_transaksi_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_transaksi_status ON public.transaksi USING btree (status, payment_status);


--
-- TOC entry 5164 (class 1259 OID 36401)
-- Name: idx_transaksi_tanggal; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_transaksi_tanggal ON public.transaksi USING btree (tanggal);


--
-- TOC entry 5165 (class 1259 OID 36402)
-- Name: idx_transaksi_user; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_transaksi_user ON public.transaksi USING btree (id_user);


--
-- TOC entry 5125 (class 1259 OID 36403)
-- Name: idx_transaksidetail_transaksi; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_transaksidetail_transaksi ON public."detailTransaksi" USING btree (id_transaksi);


--
-- TOC entry 5146 (class 1259 OID 36404)
-- Name: uq_payment_notification_event; Type: INDEX; Schema: public; Owner: postgres
--

CREATE UNIQUE INDEX uq_payment_notification_event ON public.payment_notification_log USING btree (event_key);


--
-- TOC entry 5215 (class 2620 OID 36405)
-- Name: transaksi trg_transaksi_audit_insert; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trg_transaksi_audit_insert AFTER INSERT ON public.transaksi FOR EACH ROW EXECUTE FUNCTION public.fn_audit_transaksi_status();


--
-- TOC entry 5216 (class 2620 OID 36406)
-- Name: transaksi trg_transaksi_audit_update; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trg_transaksi_audit_update AFTER UPDATE OF status, payment_status ON public.transaksi FOR EACH ROW WHEN ((((old.status)::text IS DISTINCT FROM (new.status)::text) OR ((old.payment_status)::text IS DISTINCT FROM (new.payment_status)::text))) EXECUTE FUNCTION public.fn_audit_transaksi_status();


--
-- TOC entry 5185 (class 2606 OID 36407)
-- Name: banner_home banner_home_created_by_fk; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.banner_home
    ADD CONSTRAINT banner_home_created_by_fk FOREIGN KEY (created_by) REFERENCES public.users(user_id) ON DELETE SET NULL;


--
-- TOC entry 5186 (class 2606 OID 36412)
-- Name: banner_home banner_home_updated_by_fk; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.banner_home
    ADD CONSTRAINT banner_home_updated_by_fk FOREIGN KEY (updated_by) REFERENCES public.users(user_id) ON DELETE SET NULL;


--
-- TOC entry 5188 (class 2606 OID 36417)
-- Name: detailBarang barangDetail_barang_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailBarang"
    ADD CONSTRAINT "barangDetail_barang_id_fkey" FOREIGN KEY (id_barang) REFERENCES public.barang(id_barang) ON DELETE CASCADE;


--
-- TOC entry 5187 (class 2606 OID 36422)
-- Name: barang barang_game_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.barang
    ADD CONSTRAINT barang_game_id_fkey FOREIGN KEY (id_game) REFERENCES public.game(id_game) ON DELETE RESTRICT;


--
-- TOC entry 5189 (class 2606 OID 36427)
-- Name: bukti_pembayaran bukti_pembayaran_pembayaran_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.bukti_pembayaran
    ADD CONSTRAINT bukti_pembayaran_pembayaran_id_fkey FOREIGN KEY (id_pembayaran) REFERENCES public.pembayaran(id_pembayaran) ON DELETE CASCADE;


--
-- TOC entry 5190 (class 2606 OID 36432)
-- Name: bukti_pembayaran bukti_pembayaran_verified_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.bukti_pembayaran
    ADD CONSTRAINT bukti_pembayaran_verified_by_fkey FOREIGN KEY (verified_by) REFERENCES public.users(user_id) ON DELETE SET NULL;


--
-- TOC entry 5200 (class 2606 OID 36437)
-- Name: payment_notification_log fk_notification_payment; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.payment_notification_log
    ADD CONSTRAINT fk_notification_payment FOREIGN KEY (id_pembayaran) REFERENCES public.pembayaran(id_pembayaran) ON DELETE SET NULL;


--
-- TOC entry 5199 (class 2606 OID 36442)
-- Name: password_reset_otp fk_password_reset_user; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.password_reset_otp
    ADD CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- TOC entry 5191 (class 2606 OID 36447)
-- Name: detailGame gameDetail_game_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailGame"
    ADD CONSTRAINT "gameDetail_game_id_fkey" FOREIGN KEY (id_game) REFERENCES public.game(id_game) ON DELETE CASCADE;


--
-- TOC entry 5197 (class 2606 OID 36452)
-- Name: kontak kontak_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.kontak
    ADD CONSTRAINT kontak_user_id_fkey FOREIGN KEY (id_user) REFERENCES public.users(user_id) ON DELETE SET NULL;


--
-- TOC entry 5198 (class 2606 OID 36457)
-- Name: paket paket_game_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.paket
    ADD CONSTRAINT paket_game_id_fkey FOREIGN KEY (id_game) REFERENCES public.game(id_game) ON DELETE RESTRICT;


--
-- TOC entry 5192 (class 2606 OID 36462)
-- Name: detailPaket paketdetail_barang_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailPaket"
    ADD CONSTRAINT paketdetail_barang_id_fkey FOREIGN KEY (id_barang) REFERENCES public.barang(id_barang) ON DELETE RESTRICT;


--
-- TOC entry 5193 (class 2606 OID 36467)
-- Name: detailPaket paketdetail_paket_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailPaket"
    ADD CONSTRAINT paketdetail_paket_id_fkey FOREIGN KEY (id_paket) REFERENCES public.paket(id_paket) ON DELETE CASCADE;


--
-- TOC entry 5201 (class 2606 OID 36472)
-- Name: pembayaran pembayaran_metode_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pembayaran
    ADD CONSTRAINT pembayaran_metode_id_fkey FOREIGN KEY (id_metode) REFERENCES public.metodepembayaran(id_metode) ON DELETE RESTRICT;


--
-- TOC entry 5202 (class 2606 OID 36477)
-- Name: pembayaran pembayaran_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pembayaran
    ADD CONSTRAINT pembayaran_transaksi_id_fkey FOREIGN KEY (id_transaksi) REFERENCES public.transaksi(id_transaksi) ON DELETE RESTRICT;


--
-- TOC entry 5203 (class 2606 OID 36482)
-- Name: sessions sessions_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_user_id_fkey FOREIGN KEY (id_user) REFERENCES public.users(user_id) ON DELETE CASCADE;


--
-- TOC entry 5204 (class 2606 OID 36487)
-- Name: topup_log topup_log_detail_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.topup_log
    ADD CONSTRAINT topup_log_detail_id_fkey FOREIGN KEY (id_detail) REFERENCES public."detailTransaksi"(id_detail) ON DELETE SET NULL;


--
-- TOC entry 5205 (class 2606 OID 36492)
-- Name: topup_log topup_log_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.topup_log
    ADD CONSTRAINT topup_log_transaksi_id_fkey FOREIGN KEY (id_transaksi) REFERENCES public.transaksi(id_transaksi) ON DELETE RESTRICT;


--
-- TOC entry 5206 (class 2606 OID 36497)
-- Name: transaksi transaksi_handled_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi
    ADD CONSTRAINT transaksi_handled_by_fkey FOREIGN KEY (handled_by) REFERENCES public.users(user_id) ON DELETE SET NULL;


--
-- TOC entry 5207 (class 2606 OID 36502)
-- Name: transaksi transaksi_metode_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi
    ADD CONSTRAINT transaksi_metode_id_fkey FOREIGN KEY (id_metode) REFERENCES public.metodepembayaran(id_metode) ON DELETE RESTRICT;


--
-- TOC entry 5210 (class 2606 OID 36507)
-- Name: transaksi_status_log transaksi_status_log_actor_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi_status_log
    ADD CONSTRAINT transaksi_status_log_actor_user_id_fkey FOREIGN KEY (actor_user_id) REFERENCES public.users(user_id) ON DELETE SET NULL;


--
-- TOC entry 5211 (class 2606 OID 36512)
-- Name: transaksi_status_log transaksi_status_log_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi_status_log
    ADD CONSTRAINT transaksi_status_log_transaksi_id_fkey FOREIGN KEY (id_transaksi) REFERENCES public.transaksi(id_transaksi) ON DELETE CASCADE;


--
-- TOC entry 5208 (class 2606 OID 36517)
-- Name: transaksi transaksi_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi
    ADD CONSTRAINT transaksi_user_id_fkey FOREIGN KEY (id_user) REFERENCES public.users(user_id) ON DELETE RESTRICT;


--
-- TOC entry 5209 (class 2606 OID 36522)
-- Name: transaksi transaksi_voucher_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transaksi
    ADD CONSTRAINT transaksi_voucher_id_fkey FOREIGN KEY (id_voucher) REFERENCES public.voucher(id_voucher) ON DELETE SET NULL;


--
-- TOC entry 5194 (class 2606 OID 36527)
-- Name: detailTransaksi transaksidetail_barang_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailTransaksi"
    ADD CONSTRAINT transaksidetail_barang_id_fkey FOREIGN KEY (id_barang) REFERENCES public.barang(id_barang) ON DELETE RESTRICT;


--
-- TOC entry 5195 (class 2606 OID 36532)
-- Name: detailTransaksi transaksidetail_paket_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailTransaksi"
    ADD CONSTRAINT transaksidetail_paket_id_fkey FOREIGN KEY (id_paket) REFERENCES public.paket(id_paket) ON DELETE RESTRICT;


--
-- TOC entry 5196 (class 2606 OID 36537)
-- Name: detailTransaksi transaksidetail_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public."detailTransaksi"
    ADD CONSTRAINT transaksidetail_transaksi_id_fkey FOREIGN KEY (id_transaksi) REFERENCES public.transaksi(id_transaksi) ON DELETE CASCADE;


--
-- TOC entry 5212 (class 2606 OID 36542)
-- Name: voucher_penggunaan voucher_penggunaan_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.voucher_penggunaan
    ADD CONSTRAINT voucher_penggunaan_transaksi_id_fkey FOREIGN KEY (id_transaksi) REFERENCES public.transaksi(id_transaksi) ON DELETE RESTRICT;


--
-- TOC entry 5213 (class 2606 OID 36547)
-- Name: voucher_penggunaan voucher_penggunaan_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.voucher_penggunaan
    ADD CONSTRAINT voucher_penggunaan_user_id_fkey FOREIGN KEY (id_user) REFERENCES public.users(user_id) ON DELETE RESTRICT;


--
-- TOC entry 5214 (class 2606 OID 36552)
-- Name: voucher_penggunaan voucher_penggunaan_voucher_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.voucher_penggunaan
    ADD CONSTRAINT voucher_penggunaan_voucher_id_fkey FOREIGN KEY (id_voucher) REFERENCES public.voucher(id_voucher) ON DELETE RESTRICT;


-- Completed on 2026-12-18 05:38:36

--
-- PostgreSQL database dump complete
--

\unrestrict toRoZUOvtNd30sEHJSBpUZj5jMxBqSADQXiwaFvcC6lIDEuHqaMCYHK7sBLWFLj

