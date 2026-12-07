# Weekly Dinner Scheduling

**Owner:** Ozan Sezen

The weekly scheduling feature is integrated into the main Swing
application. It uses the signed-in session and shared favorites storage
for loading weeks, assigning or replacing saved recipes, and clearing
dinners. Assigned recipes open the shared ingredients and instructions
screen. A standalone development preview remains available.

## Scope and domain rules

- A week runs from Monday through Sunday.
- A plan belongs to one user and one week.
- Each date has at most one assigned dinner.
- A dinner contains a RecipeKey and a serving count from 1 to 12.
- Assigning a dinner requires the recipe to be saved by the current user.
- An occupied date requires explicit replacement confirmation.
- MealPlan is immutable: editing produces a new plan.
- A missing stored week loads as an empty plan at revision zero.
- Saving checks the expected revision and increments it on success.
- A failed write preserves the previously stored plan.
- Recipe metadata and thumbnails are presentation information.
  Their availability does not determine whether a dinner can be saved.

## Clean Architecture layers

| Layer | Weekly scheduling responsibilities |
| --- | --- |
| Entities | MealPlan, WeekKey, DinnerSlot, and shared UserId and RecipeKey types |
| Application business rules | LoadMealPlanInteractor, SetDinnerInteractor, RemoveDinnerInteractor, input/output boundaries, and transfer data |
| Application ports | MealPlanRepository, MealPlanSession, SavedRecipeLookup, and MealPlanSnapshot |
| Interface adapters | Scheduling controllers, presenters, MealPlanViewModel, MealPlanState, and UiDispatcher |
| Frameworks and drivers | Swing views/components, JsonMealPlanRepository, SwingUiDispatcher, and RecipeDisplayLoader |
| Assembly and lifecycle | WeeklyPlannerFactory, WeeklyPlannerFeature, and WeeklyPlannerCoordinator |

The application ports are physically located in the `interfaces`
package. They specify what the scheduling use cases require from
external components.

The interactors depend on these interfaces rather than concrete
JSON, Swing, or session implementations.

## Entity class diagram

```mermaid
classDiagram
    direction TB

    class MealPlan {
        -WeekKey weekKey
        -Map dinners
        +getWeekKey() WeekKey
        +getDinners() Map
        +getDinner(LocalDate date) Optional~DinnerSlot~
        +withDinner(LocalDate date, DinnerSlot dinner) MealPlan
        +withoutDinner(LocalDate date) MealPlan
    }

    class WeekKey {
        <<record>>
        -UserId userId
        -LocalDate weekStart
        +userId() UserId
        +weekStart() LocalDate
        +contains(LocalDate date) boolean
    }

    class DinnerSlot {
        <<record>>
        -RecipeKey recipeKey
        -int numServings
        +recipeKey() RecipeKey
        +numServings() int
    }

    class UserId {
        <<record>>
        -String value
        +value() String
    }

    class RecipeKey {
        -String provider
        -String id
        +getProvider() String
        +getId() String
        +equals(Object other) boolean
        +hashCode() int
    }

    MealPlan --> "1" WeekKey : weekKey
    MealPlan --> "0..7" DinnerSlot : dinners indexed by date
    WeekKey --> "1" UserId : userId
    DinnerSlot --> "1" RecipeKey : recipeKey
```

`dinners` is an immutable `Map<LocalDate, DinnerSlot>`.
Every stored date must belong to the plan's week.

Storage revision belongs to `MealPlanSnapshot`, rather than MealPlan.
The snapshot combines a MealPlan with its revision.

## Boundary and dependency diagram

This diagram shows selected dependencies for assigning a dinner.
Loading and removing dinners use the same boundary structure.

```mermaid
classDiagram
    direction TB

    class SetDinnerInputBoundary {
        <<interface>>
    }

    class SetDinnerOutputBoundary {
        <<interface>>
    }

    class MealPlanRepository {
        <<interface>>
    }

    SetDinnerController --> SetDinnerInputBoundary : calls
    SetDinnerInteractor ..|> SetDinnerInputBoundary
    SetDinnerInteractor --> SetDinnerOutputBoundary : presents result
    SetDinnerPresenter ..|> SetDinnerOutputBoundary
    SetDinnerPresenter --> MealPlanViewModel : updates
    SetDinnerInteractor --> MealPlanRepository : loads and saves
    JsonMealPlanRepository ..|> MealPlanRepository
```

A dashed line with a hollow triangle means that a class implements
an interface. A normal arrow indicates a dependency.

SetDinnerInteractor also uses MealPlanSession and SavedRecipeLookup.
These ports supply the current user and saved-recipe membership.

| Action | Controller | Interactor | Presenter |
| --- | --- | --- | --- |
| Load week | LoadMealPlanController | LoadMealPlanInteractor | LoadMealPlanPresenter |
| Assign or replace | SetDinnerController | SetDinnerInteractor | SetDinnerPresenter |
| Clear dinner | RemoveDinnerController | RemoveDinnerInteractor | RemoveDinnerPresenter |

Each interactor implements its corresponding input boundary.
Each presenter implements its corresponding output boundary.

## Common UI execution path

1. The view receives a user action.
2. WeeklyPlannerCoordinator begins a ViewModel request and obtains
   its request ID.
3. The coordinator creates the request's controller, interactor,
   and presenter, then submits the operation to the scheduling worker.
4. The controller creates input data and calls the input boundary.
5. The interactor uses entities and application ports to perform
   the operation.
6. The interactor reports output through its output boundary.
7. The presenter uses UiDispatcher to update MealPlanViewModel
   on Swing's event thread.
8. The observing view redraws from the updated state.

Interactor results are delivered through presenters, rather than
returned as display data to controllers.

The ViewModel ignores results whose request ID is no longer current.
Successful plan output must also match the selected user and week.

## Load a week

The interactor validates the request, obtains the current user through
MealPlanSession, and validates the Monday-starting WeekKey.

```mermaid
sequenceDiagram
    participant C as LoadMealPlanController
    participant I as LoadMealPlanInteractor
    participant R as MealPlanRepository
    participant P as LoadMealPlanPresenter
    participant M as MealPlanViewModel

    C->>I: execute(inputData)
    Note over I: Validate input, read session, and validate WeekKey

    alt Invalid input or no signed-in user
        I->>P: prepareFailView(INVALID_INPUT or NOT_SIGNED_IN)
        P->>M: Dispatch acceptFailure(requestId, failure)
    else Valid authenticated request
        I->>R: load(weekKey)

        alt Read fails or stored data is invalid
            R--xI: MealPlanStorageException
            I->>P: prepareFailView(STORAGE_ERROR)
            P->>M: Dispatch acceptFailure(requestId, failure)
        else Load succeeds
            R-->>I: MealPlanSnapshot
            Note over I,R: Missing week returns an empty plan at revision zero
            I->>P: prepareSuccessView(outputData)
            P->>M: Dispatch acceptPlan(requestId, plan, message)
        end
    end
```

A load failure retains the previous snapshot in the ViewModel.
The view displays dinners only when that snapshot matches the
currently selected user and week.

## Assign or replace a dinner

Before submitting the request, the view validates the typed serving
count. If the displayed date is occupied, it asks for confirmation.
Canceling this dialog stops the request before the controller is called.

The interactor independently enforces the domain rules and replacement
confirmation. The UI confirmation alone does not bypass those checks.

```mermaid
sequenceDiagram
    participant C as SetDinnerController
    participant I as SetDinnerInteractor
    participant R as MealPlanRepository
    participant F as SavedRecipeLookup
    participant P as SetDinnerPresenter

    C->>I: execute(inputData)
    Note over I: Validate request, session, week, date, recipe key, and servings

    alt Invalid input or no signed-in user
        I->>P: prepareFailView(INVALID_INPUT or NOT_SIGNED_IN)
    else Valid authenticated request
        I->>R: load(weekKey)

        alt Read fails
            R--xI: MealPlanStorageException
            I->>P: prepareFailView(STORAGE_ERROR)
        else Load succeeds
            R-->>I: Current snapshot

            alt Expected revision differs
                I->>P: prepareFailView(CONFLICT)
            else Revision matches
                I->>F: isSaved(userId, recipeKey)

                alt Favorites lookup fails
                    F--xI: MealPlanStorageException
                    I->>P: prepareFailView(STORAGE_ERROR)
                else Recipe is not saved
                    F-->>I: false
                    I->>P: prepareFailView(RECIPE_NOT_SAVED)
                else Recipe is saved
                    F-->>I: true

                    alt Date occupied without confirmation
                        I->>P: prepareFailView(REPLACEMENT_REQUIRED)
                    else Assignment permitted
                        Note over I: Create a new MealPlan using withDinner
                        I->>R: save(updatedPlan, currentRevision)

                        alt Revision changed before saving
                            R--xI: MealPlanConflictException
                            I->>P: prepareFailView(CONFLICT)
                        else Write fails
                            R--xI: MealPlanStorageException
                            I->>P: prepareFailView(STORAGE_ERROR)
                        else Save succeeds
                            R-->>I: Saved snapshot with incremented revision
                            I->>P: prepareSuccessView(outputData)
                        end
                    end
                end
            end
        end
    end

    Note over P: Dispatches the result to MealPlanViewModel using the request ID
```

The success output includes the complete saved plan and whether
an existing dinner was replaced. The presenter reports success only
after the repository confirms the save.

## Clear a dinner

Removing a dinner preserves the assignments on every other date.
Clearing an already empty date succeeds without writing a new revision,
provided the supplied revision is current.

```mermaid
sequenceDiagram
    participant C as RemoveDinnerController
    participant I as RemoveDinnerInteractor
    participant R as MealPlanRepository
    participant P as RemoveDinnerPresenter
    participant M as MealPlanViewModel

    C->>I: execute(inputData)
    Note over I: Validate request, session, week, and selected date

    alt Invalid input or no signed-in user
        I->>P: prepareFailView(INVALID_INPUT or NOT_SIGNED_IN)
        P->>M: Dispatch acceptFailure(requestId, failure)
    else Valid authenticated request
        I->>R: load(weekKey)

        alt Read fails
            R--xI: MealPlanStorageException
            I->>P: prepareFailView(STORAGE_ERROR)
            P->>M: Dispatch acceptFailure(requestId, failure)
        else Load succeeds
            R-->>I: Current snapshot

            alt Expected revision differs
                I->>P: prepareFailView(CONFLICT)
                P->>M: Dispatch acceptFailure(requestId, failure)
            else Date already empty
                I->>P: prepareSuccessView(removed=false, unchanged plan)
                P->>M: Dispatch acceptPlan(requestId, plan, message)
            else Date contains a dinner
                Note over I: Create a new MealPlan using withoutDinner
                I->>R: save(updatedPlan, currentRevision)

                alt Revision conflict or write failure
                    R--xI: Conflict or storage exception
                    I->>P: prepareFailView(CONFLICT or STORAGE_ERROR)
                    P->>M: Dispatch acceptFailure(requestId, failure)
                else Save succeeds
                    R-->>I: Saved snapshot with incremented revision
                    I->>P: prepareSuccessView(removed=true, saved plan)
                    P->>M: Dispatch acceptPlan(requestId, plan, message)
                end
            end
        end
    end
```

## Other UI and failure behavior

| Situation | Behavior |
| --- | --- |
| Invalid typed servings | View shows validation feedback without submitting an assignment |
| Replacement canceled | Existing dinner remains; no assignment request is submitted |
| Revision conflict | Last loaded plan is retained; further editing requires a reload |
| Save failure | Last successfully displayed plan is retained |
| Empty favorites | Normal empty-state message; assigning is unavailable, but existing dinners can still be cleared |
| Favorites-storage failure | Separate error feedback rather than an empty-list success message |
| Recipe metadata lookup failure | Recipe key is displayed as fallback content |
| Thumbnail failure | Available recipe name remains; the card displays an image placeholder |
| Older week or session result | ViewModel ignores the outdated request ID |
| Older favorites result | WeeklyPlannerFeature rejects the outdated request or user |
| Older thumbnail result | MealSlotPanel ignores the outdated render version |
| Logout | MainWindow closes the weekly feature, clearing its ViewModel and invalidating pending results |
| Feature disposal | Listeners and cache are released, results invalidated, and worker shutdown requested |

## Assembly and lifecycle

WeeklyPlannerFactory constructs the ViewModel, coordinator, view,
display loader, UI dispatcher, and worker executors.

WeeklyPlannerFeature exposes:

| Method | Responsibility |
| --- | --- |
| `getView()` | Supplies the Swing panel to its host |
| `setOnRecipeRequested(...)` | Connects a planned dinner to the host application's recipe-details navigation |
| `open()` | Binds the current session when needed and loads the selected week |
| `sessionChanged()` | Resets session-specific state and loads the new user's week when signed in |
| `beginSavedRecipesLoad()` | Starts a favorites refresh and returns its request ID |
| `acceptSavedRecipeKeys(...)` | Accepts current favorites and obtains display metadata |
| `showSavedRecipesError(...)` | Reports a current favorites request's storage failure |
| `close()` | Permanently disposes the feature's resources |

The feature reads the session through MealPlanSession.
The host application owns login and logout.

Use `open()` when showing the weekly screen again.
Use `close()` when permanently disposing it.

## SOLID considerations

- **Single responsibility:** entities enforce domain rules; interactors
  execute scheduling operations; presenters update display state;
  repositories perform persistence.
- **Open/closed:** another storage adapter can implement
  MealPlanRepository without changing scheduling interactors.
- **Liskov substitution:** repository implementations must preserve
  the same missing-week, revision-checking, and failed-write contracts.
- **Interface segregation:** each scheduling operation has its own
  input/output boundaries, and MealPlanSession exposes only the user
  information scheduling requires.
- **Dependency inversion:** scheduling interactors depend on application
  ports and output boundaries rather than concrete storage or UI classes.

## Integration and verification status

MainWindow hosts the weekly feature and supplies AppBuilder's shared
meal-plan repository, login session, saved-recipe lookup, and recipe
gateway. Main-application plans use `data/meal-plans.json`.

MainWindow calls `open()` when showing Weekly plan and starts a favorites
load through `beginSavedRecipesLoad()`. Results use
`acceptSavedRecipeKeys(...)` or `showSavedRecipesError(...)` with that
request's ID. Successful favorite saves and removals also trigger a
weekly-options refresh. A lock keeps overlapping weekly favorites
workers from overwriting each other's shared result during capture.
The feature rejects obsolete request IDs and account results.

The host connects `setOnRecipeRequested(...)` to the existing
RecipeDetailsView. The Back action returns to the same weekly view
without recreating it. Logout and window disposal close the feature.

The development preview retains an isolated session and stores its plans
in `data/weekly-preview/meal-plans.json`.

### Automated verification

Latest verified run on 2026-12-05: **156 tests passed**, with zero failures,
errors, or skipped tests.

| Area | Tests |
| --- | ---: |
| Scheduling entities | 20 |
| Load, assign/replace, and remove interactors | 35 |
| JSON persistence and revision conflicts | 29 |
| ViewModel and presenters | 30 |
| Coordinator | 18 |
| Feature lifecycle, favorites refresh, and session guards | 16 |
| Dinner-card navigation | 8 |
| **Total** | **156** |

### Manual verification

Full-application checks passed for restart persistence, separate plans
across weeks and accounts, replacement cancellation and confirmation,
clearing one date without changing others, navigation to recipe details
and back, and favorites updates in the weekly dropdown.