"""Run the DevConnect HTTP checklist against a local PostgreSQL-backed application."""

import argparse
import json
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import Request, urlopen
from uuid import uuid4


class Api:
    def __init__(self, base_url):
        self.base_url = base_url.rstrip("/")
        self.checks = 0

    def request(self, method, path, status=200, payload=None):
        data = json.dumps(payload).encode() if payload is not None else None
        request = Request(self.base_url + path, data, {"Content-Type": "application/json"}, method=method)
        try:
            response = urlopen(request, timeout=10)
        except HTTPError as error:
            response = error
        with response:
            body = response.read()
            assert response.status == status, f"{method} {path}: expected {status}, got {response.status}: {body}"
        self.checks += 1
        return json.loads(body) if body else None


DEVELOPERS = "/api/v1/developers"
PROJECTS = "/api/v1/projects"
DEVELOPER_FIELDS = {
    "id", "name", "email", "phoneNumber", "bio", "yearsOfExperience", "city",
    "githubUrl", "linkedInUrl", "skillIds", "createdAt", "updatedAt",
}
PROJECT_FIELDS = {
    "projectId", "projectTitle", "projectDescription", "projectOwnerId",
    "gitHubUrl", "skills", "techStackIds", "memberIds", "projectCreatedAt",
}


def run_checks(api, java_id, spring_id):
    run_id = uuid4().hex
    phone_prefix = str(int(run_id[:12], 16)).zfill(15)
    owner_request = {
        "name": "Lab Owner",
        "email": f"owner-{run_id}@example.com",
        "phoneNumber": f"+91-{phone_prefix}1",
        "bio": "Builds Java apps",
        "yearsOfExperience": 1.5,
        "city": "Bengaluru",
        "githubUrl": "https://example.com/owner",
        "linkedInUrl": "https://example.com/profile",
        "skillIds": [java_id],
    }
    member_request = {
        **owner_request,
        "name": "Lab Member",
        "email": f"member-{run_id}@example.com",
        "phoneNumber": f"+91-{phone_prefix}2",
        "skillIds": [],
    }
    owner = api.request("POST", DEVELOPERS, 201, owner_request)
    member = api.request("POST", DEVELOPERS, 201, member_request)
    owner_path = f"{DEVELOPERS}/{owner['id']}"
    member_path = f"{DEVELOPERS}/{member['id']}"

    assert set(owner) == DEVELOPER_FIELDS
    assert owner["createdAt"] and owner["updatedAt"] is None
    assert api.request("GET", owner_path) == owner
    assert {owner["id"], member["id"]} <= {row["id"] for row in api.request("GET", DEVELOPERS)}

    updated = api.request("PUT", owner_path, payload={
        **owner_request, "name": "Updated Owner", "city": None,
        "githubUrl": None, "linkedInUrl": None, "skillIds": [java_id, spring_id],
    })
    assert updated["id"] == owner["id"] and updated["createdAt"] == owner["createdAt"]
    assert updated["name"] == "Updated Owner" and updated["city"] is None
    assert updated["linkedInUrl"] is None and updated["githubUrl"] is None
    assert updated["skillIds"] == sorted([java_id, spring_id]) and updated["updatedAt"]

    owner_after_patch = api.request("PATCH", owner_path, payload={"city": "Bengaluru", "bio": None})
    assert owner_after_patch == {**updated, "city": "Bengaluru", "updatedAt": owner_after_patch["updatedAt"]}
    assert api.request("GET", owner_path) == owner_after_patch

    dev_matches = api.request("GET", f"{DEVELOPERS}/search?skill=jAvA")
    assert [row for row in dev_matches if row["id"] == owner["id"]] == [owner_after_patch]
    assert api.request("GET", f"{DEVELOPERS}/search?skill={run_id}") == []

    missing = 999999999
    api.request("GET", f"{DEVELOPERS}/{missing}", 404)
    api.request("PUT", f"{DEVELOPERS}/{missing}", 404, owner_request)
    api.request("PATCH", f"{DEVELOPERS}/{missing}", 404, {"city": "Pune"})
    api.request("POST", DEVELOPERS, 409, {**owner_request, "phoneNumber": f"+91-{phone_prefix}3"})
    api.request("POST", DEVELOPERS, 409, {**owner_request, "email": f"other-{run_id}@example.com"})
    api.request("PATCH", member_path, 409, {"phoneNumber": owner["phoneNumber"]})
    api.request("PATCH", member_path, 404, {"skillIds": [missing]})
    api.request("PATCH", member_path, 400, {"skillIds": [None]})
    assert api.request("GET", member_path) == member

    project_request = {
        "projectTitle": "DevConnect Demo",
        "projectDescription": "API checks for the Group C lab",
        "projectOwnerId": owner["id"],
        "gitHubUrl": "https://example.com/project",
        "skills": ["Java", "PostgreSQL"],
        "techStackIds": [java_id, spring_id],
        "memberIds": [owner["id"], member["id"]],
    }
    project = api.request("POST", PROJECTS, 201, project_request)
    assert set(project) == PROJECT_FIELDS and project["projectCreatedAt"]
    project_id = project["projectId"]
    project_path = f"{PROJECTS}/{project_id}"

    assert api.request("GET", project_path) == project
    assert project in api.request("GET", PROJECTS)
    for term in ("jAvA", "Spring Boot", "postgresql"):
        matches = api.request("GET", f"{PROJECTS}/search?{urlencode({'skill': term})}")
        assert [row for row in matches if row["projectId"] == project_id] == [project]

    assert api.request("GET", f"{PROJECTS}/search?skill={run_id}") == []
    assert api.request("GET", f"{PROJECTS}/developer/{owner['id']}") == [project]
    assert api.request("GET", f"{PROJECTS}/developer/{member['id']}") == [project]
    api.request("GET", f"{PROJECTS}/developer/{missing}", 404)

    project_after_put = api.request("PUT", project_path, payload={
        "projectTitle": "DevConnect Lab",
        "projectDescription": "Replaced project description",
        "projectOwnerId": owner["id"],
        "skills": ["Java"],
        "techStackIds": [spring_id],
        "memberIds": [member["id"]],
    })
    assert project_after_put == {
        **project, "projectTitle": "DevConnect Lab", "projectDescription": "Replaced project description",
        "gitHubUrl": None, "skills": ["Java"], "techStackIds": [spring_id], "memberIds": [member["id"]],
    }
    project_after_patch = api.request("PATCH", project_path, payload={
        "projectTitle": "DevConnect Verified",
        "projectDescription": None,
        "projectOwnerId": member["id"],
        "memberIds": [],
    })
    assert project_after_patch == {
        **project_after_put, "projectTitle": "DevConnect Verified",
        "projectOwnerId": member["id"], "memberIds": [],
    }
    assert api.request("GET", project_path) == project_after_patch
    assert api.request("GET", f"{PROJECTS}/developer/{owner['id']}") == []
    assert api.request("GET", f"{PROJECTS}/developer/{member['id']}") == [project_after_patch]

    api.request("GET", f"{PROJECTS}/{missing}", 404)
    api.request("PUT", f"{PROJECTS}/{missing}", 404, project_request)
    api.request("PATCH", f"{PROJECTS}/{missing}", 404, {"skills": []})
    api.request("POST", PROJECTS, 400, {"projectTitle": "Missing owner and description"})
    api.request("POST", PROJECTS, 404, {**project_request, "projectOwnerId": missing})
    api.request("PATCH", project_path, 404, {"memberIds": [missing], "projectTitle": "Rolled back"})
    api.request("PATCH", project_path, 404, {"techStackIds": [missing]})
    api.request("PATCH", project_path, 409, {"memberIds": [owner["id"], owner["id"]]})
    assert api.request("GET", project_path) == project_after_patch

    return {
        "developer": owner_after_patch, "project": project_after_patch,
        "previous_owner_id": owner["id"], "current_owner_id": member["id"],
    }


def verify_after_restart(api, state):
    developer = state["developer"]
    project = state["project"]
    assert api.request("GET", f"{DEVELOPERS}/{developer['id']}") == developer
    assert api.request("GET", f"{PROJECTS}/{project['projectId']}") == project
    assert api.request("GET", f"{PROJECTS}/developer/{state['previous_owner_id']}") == []
    assert api.request("GET", f"{PROJECTS}/developer/{state['current_owner_id']}") == [project]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--state", type=Path, required=True)
    parser.add_argument("--after-restart", action="store_true")
    parser.add_argument("--java-id", type=int)
    parser.add_argument("--spring-id", type=int)
    args = parser.parse_args()
    api = Api(args.base_url)

    if args.after_restart:
        verify_after_restart(api, json.loads(args.state.read_text()))
    else:
        if args.java_id is None or args.spring_id is None:
            parser.error("--java-id and --spring-id are required for the first run")
        args.state.write_text(json.dumps(run_checks(api, args.java_id, args.spring_id), indent=2))
    print(f"Passed {api.checks} HTTP checks")


if __name__ == "__main__":
    main()
