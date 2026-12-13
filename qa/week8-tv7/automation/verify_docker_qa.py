"""Verify HTTP and SQL persistence on the dedicated Week 8 Docker project."""

import argparse
import json
import os
import subprocess
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

BASE = "http://127.0.0.1:15081"
DB_CONTAINER = "irisweek8tv7qa-postgres-1"
API_CONTAINER = "irisweek8tv7qa-api-1"


class NoRedirects(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def request(opener, method, route, body=None, bearer=None, media_type="application/json"):
    headers = {"Accept": "application/json"}
    data = None
    if body is not None:
        data = body if isinstance(body, bytes) else json.dumps(body).encode("utf-8")
        headers["Content-Type"] = media_type
    if bearer:
        headers["Authorization"] = f"Bearer {bearer}"
    req = urllib.request.Request(BASE + route, data, headers, method=method)
    try:
        with opener.open(req, timeout=15) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        try:
            return error.code, json.load(error)
        except ValueError:
            return error.code, {}


def docker_output(docker, *arguments):
    return subprocess.run(
        [docker, *arguments], check=True, capture_output=True, text=True, timeout=25
    ).stdout.strip()


def verify_target(docker):
    for name in (DB_CONTAINER, API_CONTAINER):
        project = docker_output(docker, "inspect", name, "--format",
                                '{{index .Config.Labels "com.docker.compose.project"}}')
        if project != "irisweek8tv7qa":
            raise RuntimeError("Container outside dedicated QA project")
    if docker_output(docker, "port", API_CONTAINER, "5000/tcp") != "127.0.0.1:15081":
        raise RuntimeError("Unexpected QA API port")


def read_database(docker, student_id):
    # student_id is generated from uuid4().hex in this process.
    sql = f"""
        BEGIN READ ONLY;
        SELECT current_database();
        SELECT (SELECT count(*) FROM students WHERE student_id = '{student_id}'),
               (SELECT count(*) FROM students WHERE student_id = '{student_id}'
                       AND full_name = 'Sinh viên QA TV7'),
               (SELECT count(*) FROM student_faces_512 WHERE student_id = '{student_id}'),
               (SELECT format_type(atttypid, atttypmod) FROM pg_attribute
                       WHERE attrelid = 'student_faces_512'::regclass AND attname = 'embedding');
        COMMIT;
    """
    lines = docker_output(docker, "exec", DB_CONTAINER, "psql", "-X", "-qAt",
                          "-v", "ON_ERROR_STOP=1", "-U", "tv7", "-d", "tv7_qa", "-c", sql).splitlines()
    if len(lines) != 2 or lines[0] != "tv7_qa":
        raise RuntimeError("Unexpected QA database response")
    count, name_matches, templates, template_type = lines[1].split("|")
    return {
        "student_rows": int(count),
        "matching_name_rows": int(name_matches),
        "server_512d_rows_for_this_metadata_registration": int(templates),
        "server_512d_schema_type": template_type,
    }


def invalid_image_body(student_id):
    boundary = "tv7-photo-" + uuid.uuid4().hex
    fields = {"student_id": student_id, "full_name": "TV7 invalid image",
              "checkin_password": uuid.uuid4().hex[:12]}
    parts = []
    for name, value in fields.items():
        parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="{name}"\r\n\r\n{value}\r\n')
    parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="photo"; filename="invalid.jpg"\r\n'
                 f'Content-Type: image/jpeg\r\n\r\ninvalid image bytes\r\n--{boundary}--\r\n')
    return "".join(parts).encode("ascii"), "multipart/form-data; boundary=" + boundary


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--docker", default="docker")
    parser.add_argument("--evidence", type=Path, required=True)
    args = parser.parse_args()
    email = os.getenv("TV7_QA_EMAIL")
    password = os.getenv("TV7_QA_PASSWORD")
    if not email or not password:
        parser.error("Set TV7_QA_EMAIL and TV7_QA_PASSWORD for the dedicated QA account")
    verify_target(args.docker)
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirects())
    student_id = "TV7QA" + uuid.uuid4().hex[:12].upper()
    evidence = {"qa_student_id": student_id, "qa_target": BASE, "checks": {}}
    checks = evidence["checks"]

    health, body = request(opener, "GET", "/health")
    checks["health"] = {"http": health, "ok": health == 200 and body == {"status": "healthy"}}
    login, body = request(opener, "POST", "/api/v1/auth/login", {"email": email, "password": password})
    access = body.get("access_token")
    refresh = body.get("refresh_token")
    checks["login"] = {"http": login, "ok": login == 200 and bool(access and refresh)}
    if checks["login"]["ok"]:
        me, me_body = request(opener, "GET", "/api/v1/auth/me", bearer=access)
        no_token, _ = request(opener, "GET", "/api/v1/auth/me")
        refreshed, refresh_body = request(opener, "POST", "/api/v1/auth/refresh", bearer=refresh)
        payload = {"student_id": student_id, "full_name": "Sinh viên QA TV7"}
        created, _ = request(opener, "POST", "/api/v1/students", payload, access)
        duplicate, duplicate_body = request(opener, "POST", "/api/v1/students", payload, access)
        invalid, invalid_body = request(opener, "POST", "/api/v1/students", {"full_name": payload["full_name"]}, access)
        duplicate_code = duplicate_body.get("error", {}).get("code")
        invalid_code = invalid_body.get("error", {}).get("code")
        db = read_database(args.docker, student_id)
        checks["me"] = {"http": me, "ok": me == 200 and isinstance(me_body, dict)}
        checks["missing_token"] = {"http": no_token, "ok": no_token == 401}
        checks["refresh"] = {"http": refreshed, "ok": refreshed == 200 and bool(refresh_body.get("access_token"))}
        checks["registration_metadata"] = {
            "http": created,
            "ok": created == 201 and db["student_rows"] == db["matching_name_rows"] == 1,
        }
        checks["duplicate"] = {
            "http": duplicate, "code": duplicate_code, "expected_code": "STUDENT_CONFLICT",
            "ok": duplicate == 409 and duplicate_code == "STUDENT_CONFLICT" and db["student_rows"] == 1,
        }
        checks["missing_student_id"] = {
            "http": invalid, "code": invalid_code, "expected_http": 422,
            "ok": invalid == 422 and invalid_code == "VALIDATION_ERROR",
        }
        checks["db_read_only"] = {"ok": db["server_512d_schema_type"] == "vector(512)", **db}
        photo_id = student_id + "IMG"
        photo, content_type = invalid_image_body(photo_id)
        photo_http, photo_body = request(opener, "POST", "/api/v1/students", photo, access, content_type)
        photo_error = photo_body.get("error", {}).get("code")
        photo_rows = read_database(docker=args.docker, student_id=photo_id)["student_rows"]
        checks["invalid_image"] = {"http": photo_http, "code": photo_error, "student_rows": photo_rows,
                                   "ok": photo_http == 422 and photo_error == "INVALID_FACE_IMAGE" and photo_rows == 0}
        env = dict(item.split("=", 1) for item in json.loads(docker_output(
            args.docker, "inspect", API_CONTAINER, "--format", "{{json .Config.Env}}")))
        if not any(env.get(key) for key in ("BREVO_SMTP_LOGIN", "BREVO_SMTP_KEY", "BREVO_SENDER_EMAIL")):
            notice = {"event": "account_created", "recipient": "qa-recipient@example.invalid", "name": "TV7 QA"}
            mail_http, mail_body = request(opener, "POST", "/api/v1/email/account-notification", notice, access)
            bad_http, bad_body = request(opener, "POST", "/api/v1/email/account-notification",
                                         {**notice, "recipient": ""}, access)
            mail_code = mail_body.get("error", {}).get("code")
            bad_code = bad_body.get("error", {}).get("code")
            checks["smtp_disabled"] = {"http": mail_http, "code": mail_code,
                                       "invalid_recipient_http": bad_http, "invalid_recipient_code": bad_code,
                                       "ok": mail_http == 503 and mail_code == "EMAIL_NOT_CONFIGURED" and
                                       bad_http == 422 and bad_code == "VALIDATION_ERROR"}
    args.evidence.parent.mkdir(parents=True, exist_ok=True)
    args.evidence.write_text(json.dumps(evidence, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(checks, ensure_ascii=False))
    return 0 if all(check["ok"] for check in checks.values()) else 1


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (RuntimeError, subprocess.SubprocessError, urllib.error.URLError, TimeoutError, ValueError) as error:
        sys.exit(f"QA environment check stopped: {type(error).__name__}")
