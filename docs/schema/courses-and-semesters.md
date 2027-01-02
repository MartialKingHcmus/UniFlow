# TV4 — semester, course and attempt

Path `users/{uid}/semesters/{semesterId}`: required `label:string`, `startDate:YYYY-MM-DD`, `endDate:YYYY-MM-DD`, `createdAt:Timestamp`; optional `timezone:string`. Owner read/write.

Path `users/{uid}/courses/{courseId}`: required `semesterId:string`, `courseCode:string`, `courseName:string`, `credits:number >= 0`, `status:PLANNED|STUDYING|PASSED|FAILED`, `createdAt:Timestamp`, `updatedAt:Timestamp`; optional `catalogCourseId:string|null`. Owner read/write. TV1/2/3 consume via CourseRepository. Example: `{"semesterId":"2026-fall","courseCode":"CSC13009","courseName":"Mobile Application Development","credits":4,"status":"STUDYING"}`.

Path `users/{uid}/courseAttempts/{attemptId}`: required `courseId:string`, `semesterId:string`, `earnedCredits:number >= 0`, `gpaCredits:number >= 0`, `countsTowardGpa:boolean`; optional `score10:number|null`, `score4:number|null`, `gradeLetter:string|null`. Owner read/write. CurriculumCourse is a catalog record; each course attempt has its own ID. GPA rules await cohort verification. Indexes: none until real sorted queries are specified.
