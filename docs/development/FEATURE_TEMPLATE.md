# Feature package template (one app module)

> **Ghi chú cập nhật:** Kế hoạch hiện hành giữ cấu trúc feature package MVVM theo domain, nhưng một nghiệp vụ có thể gồm nhiều màn hình/sheet/dialog. Xem [quy ước UX hiện hành](../UNIFLOW_PLAN_CURRENT.html#ux) và [đặc tả kỹ thuật V2](../UNIFLOW_ENGINEERING_V2.html).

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

Put tests in `src/test` or `src/androidTest`. Keep cross-feature interfaces in `core/model` and follow the [Android ADR](../architecture/ADR-001-android-ui.md) for wiring and state. The learning [CourseListExample](../../android/app/src/main/java/vn/hcmus/uniflow/feature/learning/ui/screen/CourseListExample.kt) illustrates constructor injection, StateFlow and four UI states with development data. Read-only Course/Semester Firebase adapters exist in `core/firebase/FirestoreAcademicReferences.kt`. See the [contract matrix](CONTRACT_MATRIX.md) for permission, mutation and integration status.
