# SmartCredit frontend

React, Vite, Tailwind CSS, React Router, Axios, and Lucide. This is a student hackathon demo; use only fictional details.

## Run
```powershell
npm ci
npm run dev
```
At http://localhost:5173. The default demo mode simulates backend responses in this browser tab; it is explicitly labeled, not an actual lender. Demo records use session storage; initial PIN is not stored in plaintext. This client-only simulated workflow is not production security.

## Connect to the real gateway
Copy `.env.example` to `.env.local` and set `VITE_API_MODE=gateway`. Restart Vite. Local API requests to /api are proxied to http://localhost:8080. No demo fallback occurs on a gateway error. To use a different gateway, set VITE_API_BASE_URL and configure CORS there.

The frontend assumes the following interface. Student 1/2 should confirm field names and endpoints before the live demonstration. Adjust only src/services/api.js if the backend contract differs.

| Method | Route | Request / response |
|---|---|---|
| POST | /api/applications | firstName, lastName, email, employmentStatus, annualSalary (USD number), existingCardCount (integer), identityDocumentType, identityDocumentNumber -> applicationId, status |
| GET | /api/applications/{id} | applicationId, status (PROCESSING/APPROVED/DOCUMENTS_REQUIRED/REJECTED), creditScore, cardType, creditLimit, optional maskedCardNumber, pinChanged |
| POST | /api/cards/credentials | applicationId, identityDocumentType, identityDocumentNumber -> cardNumber, initialPin (one-time) |
| POST | /api/cards/pin/change | cardNumber, identityDocumentType, identityDocumentNumber, initialPin, newPin, confirmPin -> success response |

The service does not store live credentials. The gateway and backend must validate identity, protect credentials and handle business rules.

## Source map
- `src/App.jsx`: routing
- `src/components/AppLayout.jsx`: responsive sidebar and shell
- `src/components/CreditCardVisual.jsx`: card rendering
- `src/pages/ApplyCard.jsx`: controlled multistep application
- `src/pages/ApplicationStatus.jsx`: tracking and current decision
- `src/pages/Dashboard.jsx`: approved card summary
- `src/pages/SetupPin.jsx`: credentials and PIN form
- `src/services/api.js`: Axios gateway adapter / explicit mode selection
- `src/services/demoApi.js`: mock-only rule engine
- `src/hooks/useApplication.js`: status polling
- `src/utils/validation.js`: input checks
- `src/index.css`: UI design and responsive layout

## Checks
```powershell
npm run build
npm run lint
```

Demo: Apply > Use sample details > Continue > Continue > Submit > wait for approval > My card > Set up PIN > Use sample identity > Claim initial credentials > enter a different four-digit PIN and confirm > Change PIN.
