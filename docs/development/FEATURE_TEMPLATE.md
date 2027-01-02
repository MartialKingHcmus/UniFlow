# Feature package template (one app module)

```text
feature/<domain>/
  ui/<screen>/          Screen, ViewModel, UiState and events
  ui/navigation/        feature route extension
  domain/model/         private business models
  domain/repository/    private interfaces
  domain/usecase/       only nontrivial rules
  data/datasource/      Firebase/local source
  data/dto/             persisted shape
  data/mapper/          DTO ↔ domain
  data/repository/      implementation
```

Put tests in `src/test` or `src/androidTest`, not a production `tests/` package. Cross-feature interfaces are in `core/model`; do not import another feature's data implementation. The learning [CourseListExample](../../android/app/src/main/java/vn/hcmus/uniflow/feature/learning/ui/screen/CourseListExample.kt) shows Screen → ViewModel (constructor-injected CourseRepository) → StateFlow and four UI states. FakeCourseRepository supplies development data. The Firebase DataSource adapter is pending TV4/Tech Lead work, so this example is not a full working feature.
