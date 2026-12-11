#!/usr/bin/env bash

set -eo pipefail

# ==========================================
# ASCON ZNMS - AUTOMATION EXECUTION ENGINE
# ==========================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_HOME="$(cd "$SCRIPT_DIR/.." && pwd)"

cd "$PROJECT_HOME"

ENVIRONMENT="local"
MODULE="ALL"

# Terminal colours
GREEN='\033[0;32m'
RED='\033[0;31m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
YELLOW='\033[1;33m'
RESET='\033[0m'

info() {
    printf "${BLUE}[INFO]${RESET} %s\n" "$1"
}

success() {
    printf "${GREEN}[SUCCESS]${RESET} %s\n" "$1"
}

error() {
    printf "${RED}[ERROR]${RESET} %s\n" "$1" >&2
}

show_help() {
    echo "Ascon ZNMS Automation Framework"
    echo ""
    echo "Usage:"
    echo "  ./scripts/run.sh [OPTIONS]"
    echo ""
    echo "Options:"
    echo "  --env NAME       Select environment"
    echo "  --module NAME    Select test module"
    echo "  --help           Display help"
    echo ""
    echo "Examples:"
    echo "  ./scripts/run.sh --env testing"
    echo "  ./scripts/run.sh --env local"
    echo "  ./scripts/run.sh --env testing --module Login"
}

# Process command-line arguments

while [[ $# -gt 0 ]]; do

    case "$1" in

        --env|--module)
            if [[ $# -lt 2 || "$2" == --* ]]; then
                error "Missing value for $1"
                exit 1
            fi

            if [[ "$1" == "--env" ]]; then
                ENVIRONMENT="$2"
            else
                MODULE="$2"
            fi

            shift 2
            ;;

        --help|-h)
            show_help
            exit 0
            ;;

        *)
            error "Unknown argument: $1"
            show_help
            exit 1
            ;;

    esac

done

# Validate environment name

if [[ ! "$ENVIRONMENT" =~ ^[a-zA-Z0-9_-]+$ ]]; then
    error "Invalid environment name"
    exit 1
fi

CONFIG_FILE="$PROJECT_HOME/environments/$ENVIRONMENT.properties"
CREDENTIAL_FILE="$PROJECT_HOME/environments/$ENVIRONMENT.env"

# Execution banner

printf "${CYAN}"
echo "======================================================"
echo "              A S C O N   Z N M S"
echo "          INTELLIGENT QA AUTOMATION ENGINE"
echo "======================================================"
printf "${RESET}"

echo " Project     : Ascon ZNMS"
echo " Environment : $ENVIRONMENT"
echo " Module      : $MODULE"
echo " Started At  : $(date '+%d-%m-%Y %H:%M:%S')"
echo " Project Home: $PROJECT_HOME"

echo "======================================================"

# Validate configuration files

if [[ ! -f "$CONFIG_FILE" ]]; then
    error "Configuration file not found: $CONFIG_FILE"
    exit 1
fi

success "Environment configuration found"

if [[ ! -f "$CREDENTIAL_FILE" ]]; then
    error "Credentials file not found: $CREDENTIAL_FILE"
    exit 1
fi

success "Environment credentials file found"

# Prevent credentials from a previous environment being reused

unset ASCON_USERNAME ASCON_PASSWORD

export AUTOMATION_ENV="$ENVIRONMENT"

source "$SCRIPT_DIR/env.sh"

if [[ -z "${ASCON_USERNAME:-}" || -z "${ASCON_PASSWORD:-}" ]]; then
    error "Required authentication credentials are missing"
    exit 1
fi

success "Authentication configuration validated"

# Validate dependencies

if ! command -v java >/dev/null 2>&1; then
    error "Java is not available"
    exit 1
fi

if ! command -v mvn >/dev/null 2>&1; then
    error "Maven is not available"
    exit 1
fi

success "Java and Maven are available"

# Determine executable test classes

if [[ "${MODULE^^}" == "ALL" ]]; then

    TEST_PATTERN="LoginTest,OverviewTest,AssetListTest"

else

    if [[ ! "$MODULE" =~ ^[a-zA-Z][a-zA-Z0-9]*$ ]]; then
        error "Invalid module name"
        exit 1
    fi

    TEST_PATTERN="${MODULE^}Test"

    if [[ ! -f "src/test/java/com/ascon/automation/tests/$TEST_PATTERN.java" ]]; then
        error "Test module not found: $MODULE"
        exit 1
    fi

fi

info "Selected test classes: $TEST_PATTERN"

# Start execution

START_TIME=$(date +%s)
RUN_MARKER=$(mktemp)

trap 'rm -f "$RUN_MARKER"' EXIT

echo "======================================================"
info "Starting automated test execution"
echo "======================================================"

EXIT_CODE=0

mvn clean test \
    "-Denv=$ENVIRONMENT" \
    "-Dtest=$TEST_PATTERN" || EXIT_CODE=$?

END_TIME=$(date +%s)
DURATION=$((END_TIME - START_TIME))

# Execution summary

echo ""
echo "======================================================"
echo "                EXECUTION SUMMARY"
echo "======================================================"

echo " Environment : $ENVIRONMENT"
echo " Module      : $MODULE"
echo " Duration    : ${DURATION} seconds"
echo " Completed   : $(date '+%d-%m-%Y %H:%M:%S')"

if [[ $EXIT_CODE -eq 0 ]]; then
    success "Maven execution completed successfully"
else
    error "Execution completed with errors or test failures"
fi

# Locate the HTML report generated during this execution

REPORT_ROOT=$(sed -n \
    's/^[[:space:]]*report\.directory[[:space:]]*=[[:space:]]*//p' \
    "$CONFIG_FILE" | tail -n 1)

REPORT_ROOT="${REPORT_ROOT:-reports}"

LATEST_REPORT=""

if [[ -d "$REPORT_ROOT" ]]; then
    LATEST_REPORT=$(find "$REPORT_ROOT" \
        -type f \
        -name "Ascon-Test-Report.html" \
        -newer "$RUN_MARKER" \
        -print | sort | tail -n 1)
fi

if [[ -n "$LATEST_REPORT" ]]; then

    REPORT_DIRECTORY="$(dirname "$LATEST_REPORT")"

    echo ""
    success "Execution report available"
    echo ""
    echo " Report directory:"
    echo " $(realpath "$REPORT_DIRECTORY")"
    echo ""

    find "$REPORT_DIRECTORY" -maxdepth 1 \
        -type f -name 'Ascon-Test-Report.*' \
        -printf ' %f\n' | sort

else

    printf "${YELLOW}[WARNING]${RESET} No new HTML report found\n"

fi

echo "======================================================"

exit "$EXIT_CODE"
