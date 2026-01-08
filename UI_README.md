# Bike Rental System - UI Documentation

## Overview

This document describes the frontend/UI for the **Bike Rental System**, a comprehensive bike rental platform built on a modern event-sourced CQRS architecture. The UI provides an intuitive interface for users to find, rent, and return bikes, while administrators can manage the fleet and monitor operations.

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Technology Stack Recommendations](#technology-stack-recommendations)
3. [Backend API Integration](#backend-api-integration)
4. [User Features](#user-features)
5. [Admin Features](#admin-features)
6. [Authentication Flow](#authentication-flow)
7. [Project Structure](#project-structure)
8. [Getting Started](#getting-started)
9. [Environment Configuration](#environment-configuration)
10. [API Endpoints Reference](#api-endpoints-reference)
11. [State Management](#state-management)
12. [Real-Time Updates](#real-time-updates)
13. [Map Integration](#map-integration)
14. [Deployment](#deployment)

---

## Architecture Overview

### System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Frontend UI                             │
│  ┌────────────┐  ┌────────────┐  ┌────────────┐            │
│  │   User     │  │   Admin    │  │   Mobile   │            │
│  │    App     │  │  Dashboard │  │    App     │            │
│  └─────┬──────┘  └─────┬──────┘  └─────┬──────┘            │
└────────┼───────────────┼───────────────┼────────────────────┘
         │               │               │
         └───────────────┼───────────────┘
                         │ HTTPS/REST + WebSocket
         ┌───────────────▼────────────────┐
         │      API Gateway (Future)       │
         │  - Rate Limiting                │
         │  - Load Balancing               │
         │  - SSL Termination              │
         └───────────────┬────────────────┘
                         │
         ┌───────────────▼────────────────┐
         │   Spring Boot Backend API      │
         │  http://localhost:8080         │
         │                                 │
         │  - RESTful APIs (WebFlux)      │
         │  - JWT Authentication          │
         │  - Event Sourcing + CQRS       │
         │  - Idempotency Support         │
         └─────────────────────────────────┘
```

### Frontend Architecture Pattern: **Feature-Based Architecture**

```
ui/
├── public/                    # Static assets
├── src/
│   ├── features/             # Feature-based modules
│   │   ├── auth/            # Authentication
│   │   ├── bikes/           # Bike management
│   │   ├── rentals/         # Rental operations (future)
│   │   ├── profile/         # User profile
│   │   └── admin/           # Admin dashboard
│   │
│   ├── shared/              # Shared components & utilities
│   │   ├── components/      # Reusable UI components
│   │   ├── hooks/          # Custom React hooks
│   │   ├── services/       # API clients
│   │   ├── utils/          # Utility functions
│   │   └── types/          # TypeScript types
│   │
│   ├── store/              # Global state management
│   │   ├── auth/           # Auth state
│   │   ├── bikes/          # Bike state
│   │   └── rentals/        # Rental state
│   │
│   ├── routes/             # Route definitions
│   ├── layouts/            # Page layouts
│   └── App.tsx             # Root component
```

---

## Technology Stack Recommendations

### Option 1: Modern React Stack (Recommended)

**Core Framework:**
- **React 18** with TypeScript
- **Vite** - Fast build tool
- **React Router v6** - Routing

**State Management:**
- **Zustand** or **Redux Toolkit** - Global state
- **TanStack Query (React Query)** - Server state & caching
- **React Hook Form** - Form management

**UI Framework:**
- **Tailwind CSS** - Utility-first styling
- **shadcn/ui** - Accessible component library
- **Lucide React** - Icon library

**Maps:**
- **React Leaflet** or **Mapbox GL JS** - Interactive maps
- **Geolocation API** - User location

**Real-Time:**
- **Socket.io Client** or **WebSockets API** - Real-time bike availability

**Testing:**
- **Vitest** - Unit testing
- **React Testing Library** - Component testing
- **Playwright** - E2E testing

**Dev Tools:**
- **ESLint + Prettier** - Code quality
- **Husky** - Git hooks
- **TypeScript** - Type safety

---

### Option 2: Next.js Full-Stack (Server-Side Rendering)

**Why Next.js:**
- Server-side rendering (SEO-friendly)
- Built-in API routes (Backend for Frontend pattern)
- Image optimization
- File-based routing

**Stack:**
- **Next.js 14** (App Router)
- **TypeScript**
- **Tailwind CSS**
- **NextAuth.js** - Authentication
- **SWR** - Data fetching
- **Prisma** (optional) - If you need a BFF database

---

### Option 3: Vue.js Ecosystem

**Stack:**
- **Vue 3** with Composition API
- **Vite**
- **Pinia** - State management
- **Vue Router**
- **Vuetify** or **PrimeVue** - UI components
- **VueUse** - Utility composition functions

---

### Option 4: Angular (Enterprise)

**Stack:**
- **Angular 17+**
- **RxJS** - Reactive programming
- **NgRx** - State management
- **Angular Material** - UI components
- **Leaflet** - Maps

---

## Backend API Integration

### Base Configuration

**Backend URL:** `http://localhost:8080`

**API Versioning:** Custom media types (content negotiation)
- Bikes: `application/vnd.bikerental.bike-v1+json`
- Users: `application/vnd.bikerental.user-v1+json`

**Authentication:** JWT Bearer tokens
- **Access Token:** Short-lived (15 minutes) - sent in `Authorization: Bearer <token>`
- **Refresh Token:** Long-lived (7 days) - sent in request body for refresh

**Required Headers:**
```typescript
{
  'Content-Type': 'application/json',
  'Accept': 'application/vnd.bikerental.bike-v1+json',
  'Authorization': 'Bearer <accessToken>',
  'X-Correlation-ID': '<uuid>',  // For distributed tracing
  'Idempotency-Key': '<uuid>'    // For POST/PUT requests (optional but recommended)
}
```

---

## User Features

### 1. Authentication

#### **Login Page**
- Email + password form
- "Remember me" checkbox
- "Forgot password?" link (future)
- Social login (Google, Facebook) - future

**API Call:**
```typescript
POST /api/auth/login
Body: { email: string, password: string }
Response: { accessToken: string, refreshToken: string }
```

#### **Registration Page**
- First name, last name, email, password
- Password strength indicator
- Terms & conditions checkbox
- Email verification notice

**API Call:**
```typescript
POST /api/users
Body: {
  firstName: string,
  lastName: string,
  email: string,
  password: string
}
Response: { userId: string, message: string }
```

#### **Email Verification**
- Token sent to email (check backend logs in MVP)
- Verification link: `/verify-email?token=<token>&userId=<userId>`

**API Call:**
```typescript
POST /api/users/{userId}/verify-email
Body: { token: string }
```

---

### 2. Bike Discovery

#### **Map View (Homepage)**
- Interactive map (Leaflet/Mapbox)
- Show all available bikes as markers
- Current user location (geolocation)
- Filter by bike type (MOUNTAIN, CITY, etc.)
- Filter by distance (within 1km, 5km, 10km)
- Bike marker colors:
  - 🟢 Green = AVAILABLE
  - 🔴 Red = IN_USE
  - 🟡 Yellow = MAINTENANCE
  - ⚫ Gray = RETIRED

**API Call:**
```typescript
GET /api/bikes?status=AVAILABLE
Response: BikeReadModel[]

interface BikeReadModel {
  bikeId: string;
  bikeType: string;
  latitude: number;
  longitude: number;
  status: 'AVAILABLE' | 'IN_USE' | 'MAINTENANCE' | 'RETIRED';
  totalRentals: number;
}
```

#### **Bike List View**
- Grid/list toggle
- Bike cards showing:
  - Bike type
  - Distance from user
  - Availability status
  - "Rent Now" button
- Sorting: Distance, Type, Popularity

---

### 3. Bike Details

**Modal/Page showing:**
- Bike type and image (placeholder)
- Current location on mini-map
- Status badge
- Distance from user
- Total rentals (social proof)
- Pricing information (future: from Rental domain)
- "Reserve Bike" button
- "Navigate to Bike" button (opens Google Maps)

---

### 4. Rental Flow (FUTURE - Core Domain)

#### **Step 1: Reservation**
- Select rental duration (hourly/daily)
- View pricing estimate
- Apply promo code
- Review terms & conditions
- "Reserve for 15 minutes" button

**API Call (Future):**
```typescript
POST /api/rentals
Body: {
  bikeId: string,
  userId: string,
  duration: { value: number, unit: 'HOUR' | 'DAY' },
  promoCode?: string
}
Response: { rentalId: string, reservationExpiresAt: string, estimatedCost: number }
```

#### **Step 2: Unlock Bike**
- QR code scanner (or manual bikeId entry)
- "Unlock Bike" button (triggers rental start)
- Timer starts counting

**API Call (Future):**
```typescript
POST /api/rentals/{rentalId}/start
Response: { unlockCode: string, startTime: string }
```

#### **Step 3: Active Rental**
- Timer showing elapsed time
- Current cost (updates every minute)
- "Extend Rental" button
- "End Rental" button
- Navigation to bike's location (in case user loses it)

**API Call (Future):**
```typescript
GET /api/rentals/{rentalId}
Response: {
  rentalId: string,
  status: 'ACTIVE',
  startTime: string,
  elapsedMinutes: number,
  currentCost: number,
  bike: { bikeId, location }
}
```

#### **Step 4: End Rental**
- Return instructions (park in designated area)
- Camera to capture bike condition (optional)
- "Lock Bike" button
- Rating prompt (1-5 stars)

**API Call (Future):**
```typescript
POST /api/rentals/{rentalId}/complete
Body: {
  bikeCondition: 'GOOD' | 'DAMAGED',
  returnLocation: { latitude, longitude },
  damageNotes?: string
}
Response: {
  finalCost: number,
  duration: string,
  receipt: { ... }
}
```

---

### 5. User Profile

#### **Profile Page**
- Display: Name, email, member since, status
- Edit profile button
- Change password
- Membership tier (future: STANDARD, PREMIUM, GOLD)
- Payment methods (future)

**API Call (Future):**
```typescript
GET /api/users/{userId}
Response: UserReadModel

interface UserReadModel {
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  status: 'VERIFIED' | 'NOT_VERIFIED' | 'SUSPENDED';
  registeredAt: string;
  roles: string[];
}
```

#### **Rental History (Future)**
- List of past rentals
- Filters: Date range, bike type
- Receipt download
- Dispute button (for billing issues)

**API Call (Future):**
```typescript
GET /api/users/{userId}/rentals?page=0&size=20
Response: {
  rentals: RentalSummary[],
  totalCount: number
}
```

---

## Admin Features

### 1. Admin Dashboard

**Overview Cards:**
- Total bikes (by status)
- Active rentals (real-time)
- Revenue today/week/month (future)
- Bikes needing maintenance

**Charts:**
- Rentals over time (line chart)
- Popular bike types (pie chart)
- Revenue trends (bar chart)
- Heatmap of bike usage by location

---

### 2. Fleet Management

#### **Bike Inventory Table**
- Columns: Bike ID, Type, Status, Location, Total Rentals, Actions
- Filters: Status, Type
- Search by bike ID
- Bulk actions: Select multiple bikes

**Actions:**
- **Register New Bike**
  ```typescript
  POST /api/bikes
  Body: {
    bikeType: 'MOUNTAIN' | 'CITY' | 'ELECTRIC',
    latitude: number,
    longitude: number
  }
  ```

- **Update Location** (GPS tracking simulation)
  ```typescript
  PUT /api/bikes/{bikeId}/update-location?lat={lat}&lon={lon}
  ```

- **Mark for Maintenance**
  ```typescript
  PUT /api/bikes/{bikeId}/maintenance
  ```

- **Complete Maintenance**
  ```typescript
  PUT /api/bikes/{bikeId}/complete-maintenance
  ```

- **Retire Bike**
  ```typescript
  DELETE /api/bikes/{bikeId}/retire
  ```

#### **Bike Details View**
- Event history (event sourcing visualization)
- Location history (map with breadcrumbs)
- Maintenance logs
- Rental history
- Performance metrics

**API Call:**
```typescript
GET /api/bikes/{bikeId}
Response: BikeReadModel
```

---

### 3. User Management (Future)

**User Table:**
- Columns: User ID, Name, Email, Status, Member Since, Total Rentals
- Search by email/name
- Filters: Status, Registration date

**Actions:**
- View user details
- Suspend user account
- Verify user manually
- View user's rental history
- Send notification

---

### 4. Rental Monitoring (Future)

**Active Rentals Table:**
- Real-time list of ongoing rentals
- Columns: Rental ID, User, Bike, Started At, Duration, Current Cost
- Actions: Contact user, end rental (emergency), extend rental

**Rental History:**
- Filters: Date range, user, bike, status
- Export to CSV
- Dispute resolution

---

## Authentication Flow

### Token Management

```typescript
// src/shared/services/authService.ts

interface AuthTokens {
  accessToken: string;
  refreshToken: string;
}

class AuthService {
  private accessToken: string | null = null;
  private refreshToken: string | null = null;

  async login(email: string, password: string): Promise<AuthTokens> {
    const response = await fetch('http://localhost:8080/api/auth/login', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Correlation-ID': crypto.randomUUID(),
      },
      body: JSON.stringify({ email, password }),
    });

    if (!response.ok) {
      const error = await response.json();
      throw new Error(error.message || 'Login failed');
    }

    const tokens: AuthTokens = await response.json();
    this.setTokens(tokens);
    return tokens;
  }

  async refreshAccessToken(): Promise<string> {
    if (!this.refreshToken) {
      throw new Error('No refresh token available');
    }

    const response = await fetch('http://localhost:8080/api/auth/refresh', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Correlation-ID': crypto.randomUUID(),
      },
      body: JSON.stringify({ refreshToken: this.refreshToken }),
    });

    if (!response.ok) {
      this.clearTokens();
      throw new Error('Token refresh failed');
    }

    const tokens: AuthTokens = await response.json();
    this.setTokens(tokens);
    return tokens.accessToken;
  }

  async logout(): Promise<void> {
    if (this.refreshToken) {
      await fetch('http://localhost:8080/api/auth/logout', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Correlation-ID': crypto.randomUUID(),
        },
        body: JSON.stringify({ refreshToken: this.refreshToken }),
      });
    }
    this.clearTokens();
  }

  private setTokens(tokens: AuthTokens): void {
    this.accessToken = tokens.accessToken;
    this.refreshToken = tokens.refreshToken;
    localStorage.setItem('accessToken', tokens.accessToken);
    localStorage.setItem('refreshToken', tokens.refreshToken);
  }

  private clearTokens(): void {
    this.accessToken = null;
    this.refreshToken = null;
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
  }

  getAccessToken(): string | null {
    return this.accessToken || localStorage.getItem('accessToken');
  }

  getRefreshToken(): string | null {
    return this.refreshToken || localStorage.getItem('refreshToken');
  }

  isAuthenticated(): boolean {
    return !!this.getAccessToken();
  }
}

export const authService = new AuthService();
```

---

### HTTP Interceptor (Axios Example)

```typescript
// src/shared/services/apiClient.ts

import axios from 'axios';
import { authService } from './authService';

const apiClient = axios.create({
  baseURL: 'http://localhost:8080',
  timeout: 10000,
});

// Request interceptor: Add auth token and correlation ID
apiClient.interceptors.request.use(
  (config) => {
    const token = authService.getAccessToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    // Add correlation ID for distributed tracing
    config.headers['X-Correlation-ID'] = crypto.randomUUID();

    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor: Handle 401 and refresh token
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    // If 401 and not already retried, refresh token
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        const newAccessToken = await authService.refreshAccessToken();
        originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
        return apiClient(originalRequest);
      } catch (refreshError) {
        // Refresh failed, redirect to login
        authService.clearTokens();
        window.location.href = '/login';
        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }
);

export default apiClient;
```

---

### Protected Route Component (React Example)

```typescript
// src/routes/ProtectedRoute.tsx

import { Navigate, Outlet } from 'react-router-dom';
import { authService } from '../shared/services/authService';

interface ProtectedRouteProps {
  allowedRoles?: string[];
}

export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({
  allowedRoles
}) => {
  const isAuthenticated = authService.isAuthenticated();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  // TODO: Check user roles when profile endpoint is available
  // const userRoles = useUserRoles();
  // if (allowedRoles && !allowedRoles.some(role => userRoles.includes(role))) {
  //   return <Navigate to="/unauthorized" replace />;
  // }

  return <Outlet />;
};
```

---

## Project Structure

### Recommended React + Vite Structure

```
ui/
├── public/
│   ├── favicon.ico
│   ├── logo.png
│   └── robots.txt
│
├── src/
│   ├── features/
│   │   ├── auth/
│   │   │   ├── components/
│   │   │   │   ├── LoginForm.tsx
│   │   │   │   ├── RegisterForm.tsx
│   │   │   │   └── EmailVerification.tsx
│   │   │   ├── hooks/
│   │   │   │   ├── useAuth.ts
│   │   │   │   └── useLogin.ts
│   │   │   ├── pages/
│   │   │   │   ├── LoginPage.tsx
│   │   │   │   └── RegisterPage.tsx
│   │   │   └── types.ts
│   │   │
│   │   ├── bikes/
│   │   │   ├── components/
│   │   │   │   ├── BikeCard.tsx
│   │   │   │   ├── BikeDetails.tsx
│   │   │   │   ├── BikeFilter.tsx
│   │   │   │   ├── BikeList.tsx
│   │   │   │   └── BikeMap.tsx
│   │   │   ├── hooks/
│   │   │   │   ├── useBikes.ts
│   │   │   │   ├── useBikeLocation.ts
│   │   │   │   └── useNearbyBikes.ts
│   │   │   ├── pages/
│   │   │   │   ├── BikesPage.tsx
│   │   │   │   └── BikeDetailsPage.tsx
│   │   │   ├── services/
│   │   │   │   └── bikeService.ts
│   │   │   └── types.ts
│   │   │
│   │   ├── rentals/ (FUTURE)
│   │   │   ├── components/
│   │   │   │   ├── RentalCard.tsx
│   │   │   │   ├── ActiveRental.tsx
│   │   │   │   ├── RentalHistory.tsx
│   │   │   │   └── ReservationForm.tsx
│   │   │   ├── hooks/
│   │   │   │   ├── useActiveRental.ts
│   │   │   │   └── useRentalHistory.ts
│   │   │   ├── pages/
│   │   │   │   ├── RentalPage.tsx
│   │   │   │   └── RentalHistoryPage.tsx
│   │   │   └── types.ts
│   │   │
│   │   ├── profile/
│   │   │   ├── components/
│   │   │   │   ├── ProfileForm.tsx
│   │   │   │   ├── ProfileHeader.tsx
│   │   │   │   └── ChangePasswordForm.tsx
│   │   │   ├── pages/
│   │   │   │   └── ProfilePage.tsx
│   │   │   └── types.ts
│   │   │
│   │   └── admin/
│   │       ├── components/
│   │       │   ├── Dashboard.tsx
│   │       │   ├── BikeTable.tsx
│   │       │   ├── UserTable.tsx
│   │       │   ├── RentalTable.tsx
│   │       │   └── Stats.tsx
│   │       ├── pages/
│   │       │   ├── AdminDashboard.tsx
│   │       │   ├── FleetManagement.tsx
│   │       │   └── UserManagement.tsx
│   │       └── types.ts
│   │
│   ├── shared/
│   │   ├── components/
│   │   │   ├── ui/
│   │   │   │   ├── Button.tsx
│   │   │   │   ├── Input.tsx
│   │   │   │   ├── Card.tsx
│   │   │   │   ├── Modal.tsx
│   │   │   │   ├── Spinner.tsx
│   │   │   │   └── Toast.tsx
│   │   │   ├── layout/
│   │   │   │   ├── Header.tsx
│   │   │   │   ├── Footer.tsx
│   │   │   │   ├── Sidebar.tsx
│   │   │   │   └── Layout.tsx
│   │   │   └── ErrorBoundary.tsx
│   │   │
│   │   ├── hooks/
│   │   │   ├── useGeolocation.ts
│   │   │   ├── useDebounce.ts
│   │   │   ├── useLocalStorage.ts
│   │   │   └── useMediaQuery.ts
│   │   │
│   │   ├── services/
│   │   │   ├── apiClient.ts
│   │   │   ├── authService.ts
│   │   │   └── websocketService.ts
│   │   │
│   │   ├── utils/
│   │   │   ├── constants.ts
│   │   │   ├── formatters.ts
│   │   │   ├── validators.ts
│   │   │   └── distance.ts
│   │   │
│   │   └── types/
│   │       ├── api.ts
│   │       ├── common.ts
│   │       └── index.ts
│   │
│   ├── store/
│   │   ├── authStore.ts
│   │   ├── bikeStore.ts
│   │   └── rentalStore.ts
│   │
│   ├── routes/
│   │   ├── AppRoutes.tsx
│   │   ├── ProtectedRoute.tsx
│   │   └── AdminRoute.tsx
│   │
│   ├── layouts/
│   │   ├── MainLayout.tsx
│   │   └── AdminLayout.tsx
│   │
│   ├── App.tsx
│   ├── main.tsx
│   └── index.css
│
├── .env.development
├── .env.production
├── .eslintrc.cjs
├── .prettierrc
├── index.html
├── package.json
├── tailwind.config.js
├── tsconfig.json
├── vite.config.ts
└── README.md
```

---

## Getting Started

### Prerequisites

- **Node.js**: v18+ (LTS recommended)
- **npm** or **pnpm** or **yarn**
- **Backend API**: Running on `http://localhost:8080`

---

### Installation

#### Option 1: Create React App with Vite

```bash
# Create new Vite project
npm create vite@latest bike-rental-ui -- --template react-ts

cd bike-rental-ui

# Install dependencies
npm install

# Install additional packages
npm install react-router-dom axios zustand react-query
npm install react-leaflet leaflet
npm install react-hook-form zod
npm install -D tailwindcss postcss autoprefixer
npm install -D @types/leaflet

# Initialize Tailwind CSS
npx tailwindcss init -p

# Install shadcn/ui (optional but recommended)
npx shadcn-ui@latest init

# Start dev server
npm run dev
```

**Access UI:** `http://localhost:5173`

---

#### Option 2: Next.js

```bash
npx create-next-app@latest bike-rental-ui --typescript --tailwind --app

cd bike-rental-ui

npm install axios swr react-leaflet leaflet
npm install next-auth
npm install -D @types/leaflet

npm run dev
```

**Access UI:** `http://localhost:3000`

---

## Environment Configuration

### `.env.development`

```env
# Backend API
VITE_API_BASE_URL=http://localhost:8080
VITE_API_TIMEOUT=10000

# Maps
VITE_MAPBOX_TOKEN=your_mapbox_token_here
VITE_DEFAULT_MAP_CENTER_LAT=40.7128
VITE_DEFAULT_MAP_CENTER_LNG=-74.0060
VITE_DEFAULT_MAP_ZOOM=13

# WebSocket (Future)
VITE_WS_URL=ws://localhost:8080/ws

# Feature Flags
VITE_ENABLE_RENTALS=false
VITE_ENABLE_PAYMENTS=false
VITE_ENABLE_ADMIN=true

# Analytics (Future)
VITE_GA_TRACKING_ID=
```

### `.env.production`

```env
VITE_API_BASE_URL=https://api.bikerental.com
VITE_API_TIMEOUT=10000
VITE_MAPBOX_TOKEN=your_production_mapbox_token
# ... rest of config
```

---

## API Endpoints Reference

### Authentication Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/auth/login` | Login user | No |
| POST | `/api/auth/refresh` | Refresh access token | No |
| POST | `/api/auth/logout` | Logout user | Yes |

---

### User Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/users` | Register new user | No |
| GET | `/api/users/{userId}` | Get user details | Yes (Owner/Admin) |
| POST | `/api/users/{userId}/verify-email` | Verify email | No |
| POST | `/api/users/{userId}/resend-verification` | Resend verification email | No |

---

### Bike Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| GET | `/api/bikes` | Get all bikes (query params: `status`) | No |
| GET | `/api/bikes/{bikeId}` | Get bike details | No |
| POST | `/api/bikes` | Register new bike | Yes (Admin) |
| PUT | `/api/bikes/{bikeId}/update-location` | Update bike location | Yes (Admin) |
| PUT | `/api/bikes/{bikeId}/maintenance` | Mark for maintenance | Yes (Admin) |
| PUT | `/api/bikes/{bikeId}/complete-maintenance` | Complete maintenance | Yes (Admin) |
| DELETE | `/api/bikes/{bikeId}/retire` | Retire bike | Yes (Admin) |

---

### Rental Endpoints (FUTURE)

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/rentals` | Initiate rental | Yes |
| GET | `/api/rentals/{rentalId}` | Get rental details | Yes (Owner/Admin) |
| POST | `/api/rentals/{rentalId}/start` | Start rental | Yes (Owner) |
| POST | `/api/rentals/{rentalId}/extend` | Extend rental | Yes (Owner) |
| POST | `/api/rentals/{rentalId}/complete` | Complete rental | Yes (Owner) |
| POST | `/api/rentals/{rentalId}/cancel` | Cancel rental | Yes (Owner) |
| GET | `/api/users/{userId}/rentals` | Get user rental history | Yes (Owner/Admin) |

---

## State Management

### Zustand Store Example

```typescript
// src/store/bikeStore.ts

import { create } from 'zustand';

interface BikeState {
  bikes: BikeReadModel[];
  selectedBike: BikeReadModel | null;
  filters: {
    status: BikeStatus | 'ALL';
    bikeType: string | 'ALL';
    maxDistance: number;
  };
  userLocation: { lat: number; lng: number } | null;

  setBikes: (bikes: BikeReadModel[]) => void;
  setSelectedBike: (bike: BikeReadModel | null) => void;
  setFilters: (filters: Partial<BikeState['filters']>) => void;
  setUserLocation: (location: { lat: number; lng: number }) => void;
}

export const useBikeStore = create<BikeState>((set) => ({
  bikes: [],
  selectedBike: null,
  filters: {
    status: 'ALL',
    bikeType: 'ALL',
    maxDistance: 10,
  },
  userLocation: null,

  setBikes: (bikes) => set({ bikes }),
  setSelectedBike: (bike) => set({ selectedBike: bike }),
  setFilters: (filters) =>
    set((state) => ({ filters: { ...state.filters, ...filters } })),
  setUserLocation: (location) => set({ userLocation: location }),
}));
```

---

### React Query Example

```typescript
// src/features/bikes/hooks/useBikes.ts

import { useQuery } from '@tanstack/react-query';
import { bikeService } from '../services/bikeService';

export const useBikes = (status?: BikeStatus) => {
  return useQuery({
    queryKey: ['bikes', status],
    queryFn: () => bikeService.getAllBikes(status),
    staleTime: 30000, // 30 seconds
    refetchInterval: 60000, // Refetch every minute
  });
};

export const useBike = (bikeId: string) => {
  return useQuery({
    queryKey: ['bike', bikeId],
    queryFn: () => bikeService.getBikeById(bikeId),
    enabled: !!bikeId,
  });
};
```

---

## Real-Time Updates

### WebSocket Integration (Future)

```typescript
// src/shared/services/websocketService.ts

import { io, Socket } from 'socket.io-client';

class WebSocketService {
  private socket: Socket | null = null;

  connect(token: string): void {
    this.socket = io('ws://localhost:8080', {
      auth: { token },
      transports: ['websocket'],
    });

    this.socket.on('connect', () => {
      console.log('WebSocket connected');
    });

    this.socket.on('disconnect', () => {
      console.log('WebSocket disconnected');
    });
  }

  // Subscribe to bike location updates
  subscribeToBikeUpdates(callback: (bike: BikeReadModel) => void): void {
    this.socket?.on('bike:updated', callback);
  }

  // Subscribe to rental updates
  subscribeToRentalUpdates(callback: (rental: any) => void): void {
    this.socket?.on('rental:updated', callback);
  }

  disconnect(): void {
    this.socket?.disconnect();
  }
}

export const websocketService = new WebSocketService();
```

**Usage in Component:**

```typescript
useEffect(() => {
  websocketService.subscribeToBikeUpdates((bike) => {
    // Update bike in store or React Query cache
    queryClient.setQueryData(['bike', bike.bikeId], bike);
  });

  return () => {
    websocketService.disconnect();
  };
}, []);
```

---

## Map Integration

### React Leaflet Example

```typescript
// src/features/bikes/components/BikeMap.tsx

import { MapContainer, TileLayer, Marker, Popup } from 'react-leaflet';
import { Icon } from 'leaflet';
import 'leaflet/dist/leaflet.css';

const bikeIcon = new Icon({
  iconUrl: '/bike-marker.png',
  iconSize: [32, 32],
  iconAnchor: [16, 32],
});

interface BikeMapProps {
  bikes: BikeReadModel[];
  center: [number, number];
  zoom: number;
  onBikeClick: (bike: BikeReadModel) => void;
}

export const BikeMap: React.FC<BikeMapProps> = ({
  bikes,
  center,
  zoom,
  onBikeClick,
}) => {
  return (
    <MapContainer
      center={center}
      zoom={zoom}
      style={{ height: '100%', width: '100%' }}
    >
      <TileLayer
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      />

      {bikes.map((bike) => (
        <Marker
          key={bike.bikeId}
          position={[bike.latitude, bike.longitude]}
          icon={bikeIcon}
          eventHandlers={{
            click: () => onBikeClick(bike),
          }}
        >
          <Popup>
            <div>
              <h3>{bike.bikeType}</h3>
              <p>Status: {bike.status}</p>
              <button onClick={() => onBikeClick(bike)}>
                View Details
              </button>
            </div>
          </Popup>
        </Marker>
      ))}
    </MapContainer>
  );
};
```

---

## Deployment

### Build for Production

```bash
# Build optimized production bundle
npm run build

# Preview production build locally
npm run preview
```

### Deployment Options

#### **Option 1: Vercel (Recommended for Next.js)**

```bash
npm install -g vercel
vercel login
vercel --prod
```

#### **Option 2: Netlify (Recommended for React/Vite)**

```bash
npm install -g netlify-cli
netlify login
netlify deploy --prod
```

**Build settings:**
- Build command: `npm run build`
- Publish directory: `dist` (Vite) or `.next` (Next.js)

#### **Option 3: AWS S3 + CloudFront**

```bash
# Build
npm run build

# Sync to S3
aws s3 sync dist/ s3://your-bucket-name --delete

# Invalidate CloudFront cache
aws cloudfront create-invalidation --distribution-id YOUR_DIST_ID --paths "/*"
```

#### **Option 4: Docker**

```dockerfile
# Dockerfile

FROM node:18-alpine AS builder

WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=builder /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

```bash
docker build -t bike-rental-ui .
docker run -p 80:80 bike-rental-ui
```

---

## Performance Optimization

### Code Splitting

```typescript
// Lazy load routes
import { lazy, Suspense } from 'react';

const BikesPage = lazy(() => import('./features/bikes/pages/BikesPage'));
const AdminDashboard = lazy(() => import('./features/admin/pages/AdminDashboard'));

function App() {
  return (
    <Suspense fallback={<LoadingSpinner />}>
      <Routes>
        <Route path="/bikes" element={<BikesPage />} />
        <Route path="/admin" element={<AdminDashboard />} />
      </Routes>
    </Suspense>
  );
}
```

### Image Optimization

- Use WebP format with PNG/JPG fallback
- Lazy load images below the fold
- Use responsive images with `srcset`
- CDN for static assets (Cloudinary, imgix)

### Bundle Size Optimization

```bash
# Analyze bundle size
npm run build -- --analyze

# Tree-shaking: Ensure ES modules imports
import { Button } from '@/components/ui/button'; // ✅ Good
import * as Components from '@/components'; // ❌ Bad
```

---

## Testing Strategy

### Unit Tests (Vitest)

```typescript
// src/features/bikes/components/BikeCard.test.tsx

import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { BikeCard } from './BikeCard';

describe('BikeCard', () => {
  it('renders bike information', () => {
    const bike = {
      bikeId: '123',
      bikeType: 'MOUNTAIN',
      status: 'AVAILABLE',
      latitude: 40.7128,
      longitude: -74.0060,
      totalRentals: 5,
    };

    render(<BikeCard bike={bike} />);

    expect(screen.getByText('MOUNTAIN')).toBeInTheDocument();
    expect(screen.getByText('AVAILABLE')).toBeInTheDocument();
  });
});
```

### Integration Tests (React Testing Library)

```typescript
// src/features/auth/LoginPage.test.tsx

import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { LoginPage } from './LoginPage';

describe('LoginPage', () => {
  it('allows user to login', async () => {
    const user = userEvent.setup();
    render(<LoginPage />);

    await user.type(screen.getByLabelText(/email/i), 'test@example.com');
    await user.type(screen.getByLabelText(/password/i), 'password123');
    await user.click(screen.getByRole('button', { name: /login/i }));

    await waitFor(() => {
      expect(screen.getByText(/welcome/i)).toBeInTheDocument();
    });
  });
});
```

### E2E Tests (Playwright)

```typescript
// tests/e2e/rental-flow.spec.ts

import { test, expect } from '@playwright/test';

test('complete rental flow', async ({ page }) => {
  // Login
  await page.goto('http://localhost:5173/login');
  await page.fill('input[name="email"]', 'test@example.com');
  await page.fill('input[name="password"]', 'password123');
  await page.click('button:has-text("Login")');

  // Find bike
  await page.goto('http://localhost:5173/bikes');
  await page.click('.bike-card:first-child');

  // Reserve bike (future)
  await page.click('button:has-text("Reserve Bike")');
  await expect(page.locator('.reservation-modal')).toBeVisible();
});
```

---

## Accessibility

### WCAG 2.1 AA Compliance

- **Semantic HTML**: Use proper heading hierarchy, landmarks
- **Keyboard Navigation**: All interactive elements accessible via keyboard
- **ARIA Labels**: For screen readers
- **Color Contrast**: Minimum 4.5:1 for text
- **Focus Indicators**: Visible focus states
- **Alt Text**: For all images
- **Form Labels**: Associated with inputs

### Example

```typescript
<button
  aria-label="Reserve this bike"
  onClick={handleReserve}
  className="focus:ring-2 focus:ring-blue-500"
>
  Reserve Bike
</button>
```

---

## Security Best Practices

1. **XSS Prevention**: Sanitize user input, use React's built-in escaping
2. **CSRF Protection**: Use `SameSite` cookies for refresh tokens
3. **Secure Storage**: Never store sensitive data in localStorage (access tokens OK, but refresh tokens should be httpOnly cookies ideally)
4. **HTTPS**: Always use HTTPS in production
5. **Content Security Policy**: Restrict resource loading
6. **Input Validation**: Validate on frontend AND backend
7. **Rate Limiting**: Prevent brute force attacks (backend + frontend UX)

---

## Troubleshooting

### Common Issues

#### 1. CORS Errors

**Problem:** `Access-Control-Allow-Origin` error when calling backend

**Solution:** Configure backend CORS (already configured in Spring Boot):

```java
// Already in backend: WebConfig.java
@Configuration
public class WebConfig {
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOrigin("http://localhost:5173");
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        // ...
    }
}
```

#### 2. Token Refresh Loop

**Problem:** Infinite loop of 401 → refresh → 401

**Solution:** Check refresh token validity before retrying

```typescript
let isRefreshing = false;

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401 && !isRefreshing) {
      isRefreshing = true;
      try {
        await authService.refreshAccessToken();
        isRefreshing = false;
        return apiClient(error.config);
      } catch {
        isRefreshing = false;
        authService.logout();
      }
    }
    return Promise.reject(error);
  }
);
```

#### 3. Map Not Rendering

**Problem:** Leaflet map shows blank

**Solution:** Import Leaflet CSS

```typescript
import 'leaflet/dist/leaflet.css';
```

---

## Contributing

### Code Style

- **TypeScript**: Strict mode enabled
- **ESLint**: Fix linting errors before committing
- **Prettier**: Auto-format on save
- **Commits**: Conventional commits (feat, fix, docs, etc.)

### Git Workflow

```bash
# Create feature branch
git checkout -b feature/bike-filters

# Make changes and commit
git add .
git commit -m "feat: add bike type filters"

# Push and create PR
git push origin feature/bike-filters
```

---

## Roadmap

### Phase 1: MVP (Current)
- ✅ Authentication (login, register, email verification)
- ✅ Bike discovery (map view, list view)
- ✅ Admin fleet management
- ❌ User profile (basic)

### Phase 2: Core Features
- ❌ Rental flow (reserve, start, extend, complete)
- ❌ Pricing engine integration
- ❌ Payment integration (Stripe)
- ❌ Rental history

### Phase 3: Advanced Features
- ❌ Real-time bike tracking (WebSocket)
- ❌ Push notifications
- ❌ Mobile app (React Native)
- ❌ Offline mode (PWA)

### Phase 4: Analytics & Optimization
- ❌ User analytics dashboard
- ❌ A/B testing
- ❌ Performance monitoring (Sentry)
- ❌ SEO optimization

---

## Support

### Documentation
- [React Documentation](https://react.dev)
- [React Router](https://reactrouter.com)
- [TanStack Query](https://tanstack.com/query)
- [Leaflet](https://leafletjs.com)
- [Tailwind CSS](https://tailwindcss.com)

### Contact
- **Email**: support@bikerental.com
- **Slack**: #bike-rental-ui
- **Issues**: GitHub Issues

---

## License

MIT License - See LICENSE file for details

---

**Last Updated:** 2026-01-08
**Version:** 1.0.0
**Status:** In Development
