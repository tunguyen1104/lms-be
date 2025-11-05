# Quiz Import/Export Excel Format Guide

## 📋 Import Quiz Format

### File Structure
The Excel file must contain **2 sheets**:

#### Sheet 1: Quiz Metadata
Key-value pairs for quiz configuration:

| Key | Value | Required |
|-----|-------|----------|
| Title | Quiz Title | Yes |
| Description | Quiz description | No |
| Type | LESSON_QUIZ or COURSE_QUIZ | Yes |
| Time Limit (minutes) | 60 | No |
| Passing Percentage | 70.0 | No |
| Max Attempts | -1 (unlimited) or number | No |
| Scoring Method | LATEST, HIGHEST, AVERAGE, FIRST | No |
| Shuffle Questions | true/false | No |
| Shuffle Answers | true/false | No |
| Show Results | true/false | No |
| Show Correct Answers | true/false | No |
| Is Active | true/false | No |

**Example:**
```
| Key                    | Value         |
|------------------------|---------------|
| Title                  | Math Quiz 1   |
| Description            | Basic math    |
| Type                   | LESSON_QUIZ   |
| Time Limit (minutes)   | 30            |
| Passing Percentage     | 60.0          |
| Max Attempts           | 3             |
| Scoring Method         | HIGHEST       |
| Shuffle Questions      | true          |
| Shuffle Answers        | true          |
| Show Results           | true          |
| Show Correct Answers   | true          |
| Is Active              | false         |
```

#### Sheet 2: Questions and Answers
Format with Type column:

| Type | Text | Explanation/IsCorrect | Points |
|------|------|----------------------|--------|
| QUESTION | What is 2+2? | Addition basics | 10.0 |
| ANSWER | 3 | false | |
| ANSWER | 4 | true | |
| ANSWER | 5 | false | |
| QUESTION | What is 3*3? | Multiplication | 15.0 |
| ANSWER | 6 | false | |
| ANSWER | 9 | true | |
| ANSWER | 12 | false | |

**Rules:**
- First column must be "QUESTION" or "ANSWER"
- Each QUESTION row contains: question text, explanation (optional), points
- Each ANSWER row contains: answer text, isCorrect (true/false)
- Answers must follow their question immediately
- At least one answer must be marked as correct for each question

## 📤 Export Format

### Export generates 3 sheets:

#### 1. Summary Sheet
- Course information
- Export metadata
- Overall statistics (total attempts, completion rate, average score)

#### 2. Detailed Results Sheet
Columns:
- Student Name
- Student Email
- Quiz Title
- Attempt Number
- Status
- Score
- Started At
- Submitted At
- Time Spent (minutes)

#### 3. Statistics by Quiz Sheet
Aggregated data per quiz:
- Quiz Title
- Total Attempts
- Completed Attempts
- Average Score
- Highest Score
- Lowest Score

## 🔧 API Usage

### Import Quiz
```http
POST /api/quizzes/import
Content-Type: multipart/form-data

Parameters:
- file: Excel file (.xlsx or .xls)
- courseId: Course ID (required)
- lessonId: Lesson ID (optional)
```

**Response:**
```json
{
  "status": "SUCCESS",
  "data": {
    "quizId": 123,
    "quizTitle": "Math Quiz 1",
    "questionsImported": 10,
    "totalAnswers": 40
  },
  "message": "Quiz imported successfully"
}
```

### Export Quiz Results
```http
GET /api/quizzes/course/{courseId}/export

Response: Excel file download
Filename format: quiz_results_course_{courseId}_{timestamp}.xlsx
```

## 💡 Tips

### For Import:
1. Use provided template Excel file
2. Ensure all required fields are filled
3. Check data types (numbers, booleans)
4. Verify each question has at least one correct answer
5. Keep answer order consistent

### For Export:
1. Teacher/Admin only
2. Exports all quiz attempts in course
3. Includes incomplete attempts
4. Useful for grading and analytics
5. Can be re-imported for archiving

## 🚨 Common Errors

### Import Errors:
- "Invalid file type" → Only .xlsx or .xls allowed
- "Course not found" → Invalid courseId
- "Lesson not found" → Invalid lessonId (if provided)
- Missing required fields → Check Sheet 1 metadata
- Invalid quiz type → Use LESSON_QUIZ or COURSE_QUIZ
- No correct answer → Each question needs ≥1 correct answer

### Export Errors:
- "Course not found" → Invalid courseId
- "Unauthorized" → Not teacher/admin of course
- Empty file → No quiz attempts in course

## 📝 Sample Template

Download sample template: [quiz_import_template.xlsx]

Or create manually following the format above.
