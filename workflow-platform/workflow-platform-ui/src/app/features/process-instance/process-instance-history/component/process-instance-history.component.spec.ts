import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ProcessInstanceHistoryComponent } from './process-instance-history.component';

describe('ProcessInstanceHistoryComponent', () => {
  let component: ProcessInstanceHistoryComponent;
  let fixture: ComponentFixture<ProcessInstanceHistoryComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProcessInstanceHistoryComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(ProcessInstanceHistoryComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
