package kz.reviewlens.model;

import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Embeddable
public class BranchAssignment {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    private boolean canImport;

    protected BranchAssignment() {
    }

    public BranchAssignment(Branch branch, boolean canImport) {
        this.branch = branch;
        this.canImport = canImport;
    }

    public Branch getBranch() {
        return branch;
    }

    public boolean isCanImport() {
        return canImport;
    }
}
