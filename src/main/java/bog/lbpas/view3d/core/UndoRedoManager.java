package bog.lbpas.view3d.core;

import bog.lbpas.view3d.core.types.Thing;
import cwlib.enums.Part;
import cwlib.structs.things.parts.PShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

public class UndoRedoManager
{
    private static final int HISTORY_LIMIT = 200;

    public interface Edit
    {
        void undo();
        void redo();
    }

    public static final class ThingState
    {
        private final Thing thing;
        private final Matrix4f transformation;
        private final Vector3f rotation;
        private final Vector3f scale;
        private final float shapeThickness;
        private final boolean hasShape;

        public ThingState(Thing thing)
        {
            this.thing = thing;
            this.transformation = new Matrix4f(thing.getTransformation());
            this.rotation = thing.rotation == null ? null : new Vector3f(thing.rotation);
            this.scale = thing.scale == null ? null : new Vector3f(thing.scale);

            PShape shape = thing.thing == null ? null : thing.thing.getPart(Part.SHAPE);
            this.hasShape = shape != null;
            this.shapeThickness = shape == null ? 0f : shape.thickness;
        }

        private void apply()
        {
            thing.setTransformation(new Matrix4f(transformation));

            if (rotation != null)
            {
                if (thing.rotation == null) thing.rotation = new Vector3f();
                thing.rotation.set(rotation);
            }

            if (scale != null)
            {
                if (thing.scale == null) thing.scale = new Vector3f();
                thing.scale.set(scale);
            }

            if (hasShape && thing.thing != null)
            {
                PShape shape = thing.thing.getPart(Part.SHAPE);
                if (shape != null)
                {
                    shape.thickness = shapeThickness;
                    thing.reloadModel();
                }
            }
        }

        private boolean matches(ThingState other)
        {
            if (other == null || thing != other.thing) return false;
            if (!transformation.equals(other.transformation)) return false;
            if (hasShape != other.hasShape) return false;
            if (hasShape && Float.compare(shapeThickness, other.shapeThickness) != 0) return false;
            if (rotation == null ? other.rotation != null : !rotation.equals(other.rotation)) return false;
            return scale == null ? other.scale == null : scale.equals(other.scale);
        }
    }

    public static final class TransformEdit implements Edit
    {
        private final List<ThingState> before;
        private final List<ThingState> after;

        public TransformEdit(List<ThingState> before, List<ThingState> after)
        {
            this.before = new ArrayList<>(before);
            this.after = new ArrayList<>(after);
        }

        public boolean hasChanges()
        {
            if (before.size() != after.size()) return true;
            for (int i = 0; i < before.size(); i++)
                if (!before.get(i).matches(after.get(i))) return true;
            return false;
        }

        @Override
        public void undo()
        {
            apply(before);
        }

        @Override
        public void redo()
        {
            apply(after);
        }

        private void apply(List<ThingState> states)
        {
            for (ThingState state : states)
                state.apply();
        }
    }

    private final Deque<Edit> undoStack = new ArrayDeque<>();
    private final Deque<Edit> redoStack = new ArrayDeque<>();

    public static List<ThingState> captureSelected(Collection<Thing> things)
    {
        List<ThingState> states = new ArrayList<>();
        if (things == null) return states;

        for (Thing thing : things)
            if (thing != null && thing.selected && thing.thing != null)
                states.add(new ThingState(thing));

        return states;
    }

    public void record(Edit edit)
    {
        if (edit == null) return;
        if (edit instanceof TransformEdit && !((TransformEdit) edit).hasChanges()) return;

        undoStack.push(edit);
        while (undoStack.size() > HISTORY_LIMIT)
            undoStack.removeLast();
        redoStack.clear();
    }

    public boolean canUndo()
    {
        return !undoStack.isEmpty();
    }

    public boolean canRedo()
    {
        return !redoStack.isEmpty();
    }

    public void undo()
    {
        if (undoStack.isEmpty()) return;
        Edit edit = undoStack.pop();
        edit.undo();
        redoStack.push(edit);
    }

    public void redo()
    {
        if (redoStack.isEmpty()) return;
        Edit edit = redoStack.pop();
        edit.redo();
        undoStack.push(edit);
    }

    public void clear()
    {
        undoStack.clear();
        redoStack.clear();
    }
}
