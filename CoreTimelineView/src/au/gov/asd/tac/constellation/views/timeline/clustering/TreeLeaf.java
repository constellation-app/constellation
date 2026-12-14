/*
 * Copyright 2010-2026 Australian Signals Directorate
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package au.gov.asd.tac.constellation.views.timeline.clustering;

/**
 *
 * @author betelgeuse
 */
public class TreeLeaf extends TreeElement implements Comparable<TreeLeaf> {

    private final int id;
    private final long datetime;

    private final int lowerDisplayPos;
    private final int upperDisplayPos;

    int vertexIdA;
    int vertexIdB;

    private int selectionCount = 0;
    private final boolean nodesSelected;

    TreeLeaf(final int transactionID, final long transactionValue, final boolean isSelected, final boolean nodesSelected, final int lowerDisplayPos,
            final int upperDisplayPos, final int vertexIdA, final int vertexIdB) {
        this.id = transactionID;
        this.datetime = transactionValue;
        this.lowerDisplayPos = lowerDisplayPos;
        this.upperDisplayPos = upperDisplayPos;
        this.vertexIdA = vertexIdA;
        this.vertexIdB = vertexIdB;

        if (isSelected) {
            selectionCount = 1;
        }
        this.nodesSelected = nodesSelected;
    }

    public int getId() {
        return id;
    }

    public long getDatetime() {
        return datetime;
    }

    @Override
    public long getLowerTimeExtent() {
        return getDatetime();
    }

    @Override
    public long getUpperTimeExtent() {
        return getDatetime();
    }

    @Override
    public int getLowerDisplayPos() {
        return lowerDisplayPos;
    }

    @Override
    public int getUpperDisplayPos() {
        return upperDisplayPos;
    }

    @Override
    public int getCount() {
        return 1;
    }

    @Override
    public int getSelectedCount() {
        return selectionCount;
    }

    @Override
    public boolean anyNodesSelected() {
        return nodesSelected;
    }

    @Override
    public int compareTo(final TreeLeaf o) {
        if (this.datetime < o.datetime) {
            return -1;
        }
        return this.datetime == o.datetime ? 0 : 1;
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 79 * hash + id;
        hash = 79 * hash + (int) (datetime ^ (datetime >>> 32));
        hash = 79 * hash + lowerDisplayPos;
        hash = 79 * hash + upperDisplayPos;
        hash = 79 * hash + vertexIdA;
        hash = 79 * hash + vertexIdB;
        hash = 79 * hash + selectionCount;
        hash = 79 * hash + (nodesSelected ? 1 : 0);
        return hash;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        
        final TreeLeaf other = (TreeLeaf) obj;
        return this.id == other.id
                && this.datetime == other.datetime
                && this.lowerDisplayPos == other.lowerDisplayPos
                && this.upperDisplayPos == other.upperDisplayPos
                && this.vertexIdA == other.vertexIdA
                && this.vertexIdB == other.vertexIdB
                && this.selectionCount == other.selectionCount
                && this.nodesSelected == other.nodesSelected;
    }
}
