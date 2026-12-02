Task: write unit tests for the {{language}} code below using {{framework}}.

Requirements:
- Cover normal behaviour, edge cases, boundary conditions, invalid input and exception handling.
  Tag each test with type NORMAL, EDGE_CASE, BOUNDARY, INVALID_INPUT or EXCEPTION.
- Tests must be deterministic and must not touch the network, real file system or real databases; use mocks/fakes
  ({{mocking}}) for collaborators.
- Use only APIs visible in the code. If the code under test is not importable as-is, state the assumption in setupNotes.
- Each test's "code" is the single test method/function. "completeTestFile" is one complete file with imports that
  contains every test.
- Explain briefly why each test matters.

{{code}}
