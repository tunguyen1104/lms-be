#!/bin/bash

# =============================================================================
# LMS Environment Setup Script
# =============================================================================

set -e

echo "🚀 LMS Environment Setup"
echo "========================"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_status() {
    echo -e "${GREEN}✓${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}⚠${NC} $1"
}

print_error() {
    echo -e "${RED}✗${NC} $1"
}

print_info() {
    echo -e "${BLUE}ℹ${NC} $1"
}

# Check if environment argument is provided
if [ $# -eq 0 ]; then
    echo "Usage: $0 [dev|prod]"
    echo ""
    echo "Examples:"
    echo "  $0 dev   - Setup development environment"
    echo "  $0 prod  - Setup production environment"
    exit 1
fi

ENVIRONMENT=$1

case $ENVIRONMENT in
    dev)
        SOURCE_FILE=".env.example"
        TARGET_FILE=".env.dev"
        print_info "Setting up DEVELOPMENT environment"
        ;;
    prod)
        SOURCE_FILE=".env.example"
        TARGET_FILE=".env.prod"
        print_info "Setting up PRODUCTION environment"
        ;;
    *)
        print_error "Invalid environment. Use 'dev' or 'prod'"
        exit 1
        ;;
esac

# Check if source file exists
if [ ! -f "$SOURCE_FILE" ]; then
    print_error "Source file $SOURCE_FILE not found!"
    exit 1
fi

# Check if target file already exists
if [ -f "$TARGET_FILE" ]; then
    print_warning "File $TARGET_FILE already exists!"
    read -p "Do you want to overwrite it? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        print_info "Setup cancelled"
        exit 0
    fi
fi

# Copy the template
cp "$SOURCE_FILE" "$TARGET_FILE"
print_status "Created $TARGET_FILE from $SOURCE_FILE"

# Generate JWT secret for production
if [ "$ENVIRONMENT" = "prod" ]; then
    print_info "Generating secure JWT secret key..."
    
    # Check if openssl is available
    if command -v openssl &> /dev/null; then
        JWT_SECRET=$(openssl rand -base64 64 | tr -d '\n')
        
        # Replace the placeholder in the file
        if [[ "$OSTYPE" == "darwin"* ]]; then
            # macOS
            sed -i '' "s/REPLACE_WITH_SECURE_RANDOM_KEY_AT_LEAST_256_BITS/$JWT_SECRET/" "$TARGET_FILE"
        else
            # Linux
            sed -i "s/REPLACE_WITH_SECURE_RANDOM_KEY_AT_LEAST_256_BITS/$JWT_SECRET/" "$TARGET_FILE"
        fi
        
        print_status "Generated secure JWT secret key"
    else
        print_warning "OpenSSL not found. Please manually generate a JWT secret key."
        print_info "You can use: openssl rand -base64 64"
    fi
fi

echo ""
print_status "Environment setup completed!"
echo ""

# Provide next steps
case $ENVIRONMENT in
    dev)
        echo "Next steps for DEVELOPMENT:"
        echo "1. Edit $TARGET_FILE and update the database credentials"
        echo "2. Make sure MySQL is running on localhost:3306"
        echo "3. Create database: CREATE DATABASE lms_dev;"
        echo "4. Run: ./gradlew bootRun"
        ;;
    prod)
        echo "Next steps for PRODUCTION:"
        echo "1. ⚠️  IMPORTANT: Edit $TARGET_FILE and update ALL values marked as REQUIRED"
        echo "2. Configure your production database and Redis"
        echo "3. Set up SMTP credentials for email functionality"
        echo "4. Update FRONTEND_BASE_URL with your actual domain"
        echo "5. Review all security settings"
        echo "6. Test the configuration in a staging environment first"
        echo ""
        print_warning "DO NOT use default values in production!"
        ;;
esac

echo ""
print_info "For more details, see:"
echo "  - ENVIRONMENT_VARIABLES.md"
echo "  - CONFIGURATION.md"