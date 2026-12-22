
# PanamaMatrix – Core Engine Design

## 1. Purpose

The Core Java Engine acts as the central coordinator of the PanamaMatrix application.

It receives pricing requests, validates them, coordinates the pricing model, and returns structured results.

## 2. Responsibilities

- Accept pricing requests.
- Validate required input.
- Coordinate pricing calculations.
- Communicate with the pricing module.
- Coordinate off-heap memory operations when required.
- Return structured pricing results.
- Handle errors and exceptions.

## 3. Proposed Core Components

| Component | Responsibility |
|---|---|
| PricingEngine | Coordinates pricing operations |
| PricingRequest | Represents incoming pricing input |
| PricingResult | Represents calculated output |
| PricingModel | Defines the pricing calculation contract |
| EngineConfiguration | Holds engine configuration |

## 4. Proposed Execution Flow

1. Receive a PricingRequest.
2. Validate request parameters.
3. Identify the applicable pricing model.
4. Execute the pricing calculation.
5. Use off-heap memory where required.
6. Construct a PricingResult.
7. Return the result to the caller.

## 5. Module Dependencies

Core Engine:
- Communicates with Pricing Models.
- Coordinates Off-Heap Memory.
- Exposes results to the application layer.

The Core Engine should not directly contain model-specific mathematical formulas.

## 6. Design Principles

- Separation of concerns.
- Loose coupling.
- Modular architecture.
- Reusable components.
- Testable interfaces.
- Safe resource management.

## 7. Off-Heap Memory Integration Contract

The `com.panamamatrix.memory` package is independent of the Core Engine pricing
types. A Core Engine component can consume it directly through
`OffHeapMemoryManager` and `MemoryBlock` without changing the public
`PricingEngine`, `PricingRequest`, `PricingResult`, or `PricingModel`
interfaces.

The owner of an allocation is responsible for releasing it. Prefer a
try-with-resources `OffHeapMemoryManager` scope for a complete operation and
call `MemoryBlock.close()` or `OffHeapMemoryManager.release(block)` when an
individual block is no longer needed. Do not close a block that is still being
used by another component.

Core Engine code should translate memory lifecycle exceptions into the
engine's existing exception-handling strategy. The memory module throws
`IllegalArgumentException` for invalid arguments and managed-block violations,
`IllegalStateException` for released or closed resources, and
`IndexOutOfBoundsException` for invalid byte offsets.

The memory module is currently available for integration but is not used by
`DefaultPricingEngine` for pricing calculations.

## 8. Pending Decisions

- Final request parameter structure.
- Pricing model selection.
- Application-level error handling strategy.
- Mentor approval of architecture.

**Status:** Initial design proposal with documented memory integration contract.
