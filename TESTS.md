# Automated Test Suite (`TESTS.md`)

Total automated tests: **21 passing tests** (17 Spring Boot / JUnit 5 backend tests + 4 Vitest / React Testing Library frontend tests).

## How to Run All Tests

### Backend (Maven / JUnit 5)
```powershell
cd backend
mvn test
```

### Frontend (Vitest + ESLint + TypeScript)
```powershell
cd frontend
npm run lint
npm run typecheck
npm run test
```

---

## Test Inventory

### 1. Cost Engine Unit Tests — `backend/src/test/java/com/meterline/tokentrim/engine/CostEngineServiceTest.java` (9 tests)
1. `baselineCalculationMatchesPublishedPerTokenRates` — Verifies raw monthly baseline math against published GPT-6.3 Astra rates ($8/1M input, $40/1M output).
2. `leversAreNeverDoubleCountedAndReconcileToBaselineMinusOptimized` — Proves `downgrade + routing + caching + batch == baseline - optimized` to the exact cent, and proves prompt caching is calculated on the post-downgrade target model rather than the discarded expensive model.
3. `mustStayFrontierBlocksSmallModelDowngradeAndRouting` — Verifies `MUST_STAY_FRONTIER` blocks mid/small model selection and enforces a `0%` routing split.
4. `prefixBelowProviderMinimumSkipsPromptCachingWithNote` — Verifies Gemini 4's 4,096-token implicit cache threshold skips caching when repeated prefix is 1,000 tokens and emits an explanatory note.
5. `alreadyEfficientStackReturnsHonestUnder50Tier` — Verifies stacks with `< $50/mo` headroom return `ALREADY_EFFICIENT` without fabricating savings.
6. `highSavingsWorkloadTriggersMeterlineCommittedCapacityOffer` — Verifies stacks with `> $1,000/mo` headroom return `HIGH_SAVINGS` and accurately compute the separate flat 20% Meterline committed discount on top of `C4`.
7. `everyLineProducesTopThreeDistinctEligibleOptions` — Verifies each line outputs up to 3 eligible alternatives including the recommended option.
8. `haikuLongContextOver100kTriggersFiveXRateAndPrefersFlatRateModel` — Verifies Claude Haiku 5.5's 5x rate jump past 100k input tokens and recommends `ministral-3-3b` ($15.10/mo vs $77.50/mo).
9. `openAiLongContextOver272kRespectsContextWindowAndLongContextMultiplier` — Verifies OpenAI's >272k long-context multiplier (2x input / 1.5x output) and excludes smaller 131k/256k context models from recommendations.

### 2. LLM Output Schema Validation Tests — `backend/src/test/java/com/meterline/tokentrim/intake/IntakeSchemaValidatorTest.java` (5 tests)
10. `validStructuredJsonParsesWithLegacyAliasAndInferredFields` — Verifies markdown-fenced JSON parsing, legacy `"gpt-4o"` alias resolution to `"gpt-6.2-sol"`, and preservation of `inferredFields`.
11. `malformedOrNonJsonOutputThrowsSchemaValidationException` — Verifies prose/non-JSON output and empty `lines` arrays fail validation cleanly.
12. `outOfRangeTokenCountsOrNegativeRequestsAreRejected` — Verifies negative/out-of-bounds token and request quantities throw `SchemaValidationException`.
13. `unknownOrHallucinatedModelIdIsRejected` — Verifies unknown/fabricated model IDs (`gpt-99-ultra-pro`) fail schema validation.
14. `proseWrappedJsonAndStringifiedNumbersResolveCleanly` — Verifies prose-wrapped JSON payloads, comma-formatted quoted integers, and Llama family alias mapping.

### 3. Abuse Protection, Fallback & Shareable Report Integration Tests — `backend/src/test/java/com/meterline/tokentrim/IntakeAndReportIntegrationTest.java` (3 tests)
15. `aiDisabledTriggersGracefulManualFallback` — Verifies `PlainEnglishIntakeService` gracefully falls back to manual form instructions when AI is turned off.
16. `dailySpendCapHardStopsBeforeExceedingFiveDollars` — Exhausts `DailySpendTrackerService` reservations against the `$4.50/day` hard cap (`225 * $0.02`) and verifies subsequent calls are blocked well below `$5/day`.
17. `publicShareReportStripsLeadEmailAndCompanyAndRendersOgPng` — Runs full `POST /api/reports` -> `POST /api/leads` -> `GET /api/reports/{slug}` -> `GET /og/{slug}.png` against Flyway + JPA, confirming email/company are absent from public JSON and `/og/{slug}.png` renders a valid PNG (`0x89 0x50 0x4E 0x47`).

### 4. Frontend Component & Persistence Tests — `frontend/src/App.test.tsx` (4 tests)
18. `renders hero, plain-English intake, and workload builder with 6 providers` — Verifies core intake and calculation controls render accessibly without login.
19. `persists workload edits in localStorage across reload` — Verifies workload edits persist cleanly in `localStorage` across component unmount/remount.
20. `switches to Model Rates tab and displays verified 6-provider pricing table` — Verifies switching workspace tabs renders the verified 6-provider rate card table.
21. `loads the Lean Stack (<$50) preset into the workload builder` — Verifies quick preset selection swaps workload lines cleanly into the builder.
