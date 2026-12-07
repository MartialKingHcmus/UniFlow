import test from 'node:test';
import assert from 'node:assert/strict';
import { text, id, date, checklist } from '../lib/project/validation.js';

test('project inputs reject malformed IDs, empty titles and unbounded timestamps', () => {
  assert.equal(text('  Project  ', 'title'), 'Project');
  for (const value of ['', '../other', 'a/b', 'x'.repeat(129)]) assert.throws(() => id(value));
  assert.throws(() => text('  ', 'title'));
  assert.equal(date(null), null);
  assert.equal(date(0), 0);
  for (const value of ['today', -1, Infinity, 0.5, 253402300800000]) assert.throws(() => date(value));
});
test('checklists require bounded titles and boolean completion state', () => {
  assert.deepEqual(checklist([{ title: ' Test ', done: false }]), [{ title: 'Test', done: false }]);
  for (const value of [null, [{ title: '', done: false }], [{ title: 'Test', done: 'yes' }], Array(31).fill({ title: 'x', done: false })]) {
    assert.throws(() => checklist(value));
  }
});
