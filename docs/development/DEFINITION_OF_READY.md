# Definition of Ready

A feature can start independent work when its owner and planned integration point can answer each item.

- Feature ID, priority, linked screen, feature package and route are identified. For shared work, record the Foundation milestone and technical/contract owner.
- Inputs, outputs, business rules, edge cases and acceptance criteria are stated. Identify affected screens and permissions.
- Producer, consumers, dependencies and data contracts are identified. If a provider is pending, agree the development interface, fake or fixture, and the limits of the fallback.
- The test plan names the appropriate layers and includes permission or session cases when relevant. Any AI path has a fallback.
- Open decisions and acceptance blockers are recorded. A developer can proceed on an isolated UI, logic or fake-backed slice when the relevant inputs are stable. Real integration waits for the required contract, permission checks and reviews.

See the [contract matrix](CONTRACT_MATRIX.md), [feature template](FEATURE_TEMPLATE.md) and [Definition of Done](DEFINITION_OF_DONE.md).
