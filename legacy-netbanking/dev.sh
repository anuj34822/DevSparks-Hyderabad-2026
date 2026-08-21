#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────
# dev.sh – Podman-based dev helper for legacy-netbanking
#
# Usage:
#   ./dev.sh build        Build the container image
#   ./dev.sh run          Start the app on http://localhost:8080/legacy-netbanking
#   ./dev.sh stop         Stop and remove the running container
#   ./dev.sh restart      Stop, rebuild, and start
#   ./dev.sh logs         Tail container logs
#   ./dev.sh init         POST /legacy-netbanking/init to seed the database
#   ./dev.sh smoke        Run smoke tests (login, transfer page reachable)
#   ./dev.sh hash <pwd>   Print the BCrypt hash of <pwd> inside the container
#   ./dev.sh shell        Open a bash shell inside the running container
# ─────────────────────────────────────────────────────────────
set -euo pipefail

IMAGE="netbanking:dev"
CONTAINER="netbanking-app"
VOLUME="netbanking-data"
PORT=8080
BASE_URL="http://localhost:${PORT}/legacy-netbanking"

# ── helpers ──────────────────────────────────────────────────
info()  { echo -e "\033[0;34m[dev]\033[0m $*"; }
ok()    { echo -e "\033[0;32m[ok]\033[0m  $*"; }
fail()  { echo -e "\033[0;31m[fail]\033[0m $*" >&2; exit 1; }

wait_for_app() {
    info "Waiting for Tomcat to start…"
    for i in $(seq 1 30); do
        if curl -sf "${BASE_URL}/" -o /dev/null 2>/dev/null || \
           curl -sf "${BASE_URL}/login.jsp" -o /dev/null 2>/dev/null; then
            ok "App is up at ${BASE_URL}"
            return 0
        fi
        sleep 2
    done
    fail "App did not start within 60 s — check: ./dev.sh logs"
}

cmd_build() {
    info "Building image: ${IMAGE}"
    podman build -t "${IMAGE}" .
    ok "Image built: ${IMAGE}"
}

cmd_run() {
    # Stop old container if running
    podman rm -f "${CONTAINER}" 2>/dev/null || true

    # Create named volume if it doesn't exist
    podman volume create "${VOLUME}" 2>/dev/null || true

    info "Starting container: ${CONTAINER}"
    podman run -d \
        --name "${CONTAINER}" \
        -p "${PORT}:8080" \
        -v "${VOLUME}:/data:Z" \
        -e JAVA_OPTS="-Dnetbanking.db.path=/data/netbanking.db" \
        "${IMAGE}"

    wait_for_app
    info "App URL: ${BASE_URL}/login.jsp"
}

cmd_stop() {
    info "Stopping ${CONTAINER}"
    podman rm -f "${CONTAINER}" 2>/dev/null && ok "Stopped" || info "Not running"
}

cmd_restart() {
    cmd_stop
    cmd_build
    cmd_run
}

cmd_logs() {
    podman logs -f "${CONTAINER}"
}

cmd_init() {
    info "Seeding database via /init …"
    HTTP=$(curl -sf -o /dev/null -w "%{http_code}" -X POST "${BASE_URL}/init")
    if [ "${HTTP}" = "200" ] || [ "${HTTP}" = "302" ]; then
        ok "Database initialized (HTTP ${HTTP})"
    else
        fail "Init failed with HTTP ${HTTP}"
    fi
}

cmd_smoke() {
    info "Running smoke tests against ${BASE_URL} …"
    FAIL=0

    # 1. Login page reachable
    HTTP=$(curl -sf -o /dev/null -w "%{http_code}" "${BASE_URL}/login.jsp")
    if [ "${HTTP}" = "200" ]; then
        ok "Login page: HTTP 200"
    else
        echo "[fail] Login page: HTTP ${HTTP}" && FAIL=1
    fi

    # 2. Login with valid credentials (admin / admin123)
    COOKIES=$(mktemp)
    HTTP=$(curl -sf -o /dev/null -w "%{http_code}" \
        -c "${COOKIES}" -b "${COOKIES}" \
        -X POST "${BASE_URL}/login.do" \
        -d "username=admin&password=admin123")
    if [ "${HTTP}" = "200" ] || [ "${HTTP}" = "302" ]; then
        ok "Login POST (admin): HTTP ${HTTP}"
    else
        echo "[fail] Login POST: HTTP ${HTTP}" && FAIL=1
    fi

    # 3. Account summary reachable after login
    HTTP=$(curl -sf -o /dev/null -w "%{http_code}" \
        -c "${COOKIES}" -b "${COOKIES}" \
        "${BASE_URL}/accountSummary.do")
    if [ "${HTTP}" = "200" ]; then
        ok "Account summary: HTTP 200"
    else
        echo "[fail] Account summary: HTTP ${HTTP}" && FAIL=1
    fi

    # 4. Transaction history reachable
    HTTP=$(curl -sf -o /dev/null -w "%{http_code}" \
        -c "${COOKIES}" -b "${COOKIES}" \
        "${BASE_URL}/transactionHistory.do")
    if [ "${HTTP}" = "200" ]; then
        ok "Transaction history: HTTP 200"
    else
        echo "[fail] Transaction history: HTTP ${HTTP}" && FAIL=1
    fi

    rm -f "${COOKIES}"

    if [ "${FAIL}" -eq 0 ]; then
        ok "All smoke tests passed"
    else
        fail "One or more smoke tests failed"
    fi
}

cmd_hash() {
    local PWD="${1:-}"
    [ -z "${PWD}" ] && fail "Usage: ./dev.sh hash <password>"
    info "Generating BCrypt hash for: ${PWD}"
    podman exec "${CONTAINER}" \
        java -cp "/usr/local/tomcat/webapps/legacy-netbanking/WEB-INF/lib/jbcrypt-0.4.jar" \
        -e "import org.mindrot.jbcrypt.BCrypt; System.out.println(BCrypt.hashpw(\"${PWD}\", BCrypt.gensalt(12)));" 2>/dev/null || \
    podman exec "${CONTAINER}" bash -c \
        "java -cp /usr/local/tomcat/webapps/legacy-netbanking/WEB-INF/lib/'*' com.bank.util.HashPrinter '${PWD}'"
}

cmd_shell() {
    podman exec -it "${CONTAINER}" bash
}

# ── dispatch ─────────────────────────────────────────────────
case "${1:-help}" in
    build)   cmd_build   ;;
    run)     cmd_run     ;;
    stop)    cmd_stop    ;;
    restart) cmd_restart ;;
    logs)    cmd_logs    ;;
    init)    cmd_init    ;;
    smoke)   cmd_smoke   ;;
    hash)    cmd_hash "${2:-}" ;;
    shell)   cmd_shell   ;;
    *)
        echo "Usage: $0 {build|run|stop|restart|logs|init|smoke|hash <pwd>|shell}"
        exit 1
        ;;
esac
